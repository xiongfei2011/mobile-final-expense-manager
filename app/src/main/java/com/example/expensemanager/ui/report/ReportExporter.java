package com.example.expensemanager.ui.report;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.model.ReportRow;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.repository.ReportRepository;
import com.example.expensemanager.ui.settings.AppSettings;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.DateRanges;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Writes a month, or every transaction, as CSV or PDF and hands it to the share sheet. */
public final class ReportExporter {
    private ReportExporter() {
    }

    static void share(AppCompatActivity activity, MonthReport report, boolean pdf,
                      String displayCurrency, @Nullable ExchangeRateEntity rate) {
        Context app = activity.getApplicationContext();
        String title = app.getString(R.string.report_title, report.month.getMonthValue(), report.month.getYear());
        String name = app.getString(R.string.report_file_name, report.month.getYear(), report.month.getMonthValue())
                + (pdf ? ".pdf" : ".csv");
        writeAndShare(activity, name, pdf ? "application/pdf" : "text/csv", title, out -> {
            if (pdf) {
                writePdf(app, report, title, displayCurrency, rate, out);
            } else {
                out.write(report.toCsv(app.getString(R.string.report_csv_header),
                                app.getString(R.string.dashboard_income), app.getString(R.string.dashboard_expense))
                        .getBytes(StandardCharsets.UTF_8));
            }
        });
    }

    /** Every transaction ever recorded, as one CSV for Excel. Hidden ones are left out, like the monthly file. */
    public static void shareAll(AppCompatActivity activity) {
        Context app = activity.getApplicationContext();
        String title = app.getString(R.string.report_all_title);
        String name = app.getString(R.string.report_all_file_name, LocalDate.now(DateRanges.ZONE).toString()) + ".csv";
        writeAndShare(activity, name, "text/csv", title, out -> {
            List<ReportRow> shown = new ArrayList<>();
            for (ReportRow row : ReportRepository.getInstance(app).getAllRows()) {
                if (!row.isHidden) {
                    shown.add(row);
                }
            }
            out.write(MonthReport.toCsv(shown, app.getString(R.string.report_csv_header),
                            app.getString(R.string.dashboard_income), app.getString(R.string.dashboard_expense))
                    .getBytes(StandardCharsets.UTF_8));
        });
    }

    private interface FileWriter {
        void write(OutputStream out) throws IOException;
    }

    /** Writes the file into cache/reports off the main thread, then opens the share sheet (mail, Drive, chat...). */
    private static void writeAndShare(AppCompatActivity activity, String name, String mime, String title,
                                      FileWriter writer) {
        Context app = activity.getApplicationContext();
        AppExecutors executors = AppExecutors.getInstance();
        executors.io().execute(() -> {
            Uri uri;
            try {
                File dir = new File(app.getCacheDir(), "reports");
                if (!dir.isDirectory() && !dir.mkdirs()) {
                    throw new IOException("Cannot create " + dir);
                }
                File file = new File(dir, name);
                try (OutputStream out = new FileOutputStream(file)) {
                    writer.write(out);
                }
                uri = FileProvider.getUriForFile(app, app.getPackageName() + ".fileprovider", file);
            } catch (IOException | RuntimeException e) {
                executors.main().execute(() ->
                        Toast.makeText(app, R.string.report_export_failed, Toast.LENGTH_SHORT).show());
                return;
            }
            executors.main().execute(() -> {
                if (activity.isDestroyed()) {
                    return; // rotated while writing; the user can tap export again
                }
                Intent send = new Intent(Intent.ACTION_SEND)
                        .setType(mime)
                        .putExtra(Intent.EXTRA_STREAM, uri)
                        .putExtra(Intent.EXTRA_SUBJECT, title)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                activity.startActivity(Intent.createChooser(send, app.getString(R.string.report_share)));
            });
        });
    }

    private static void writePdf(Context context, MonthReport report, String title,
                                 String displayCurrency, @Nullable ExchangeRateEntity rate,
                                 OutputStream out)
            throws IOException {
        PdfDocument document = new PdfDocument();
        try {
            Pages pages = new Pages(document);
            pages.line(title, null, pages.heading);
            String currencyNote = AppSettings.displayCurrencyNote(context, displayCurrency, rate);
            if (currencyNote != null) {
                pages.line(currencyNote, null, pages.text);
            }
            pages.line(context.getString(R.string.dashboard_income),
                    CurrencyFormatter.formatDisplay(report.income, displayCurrency, rate), pages.text);
            pages.line(context.getString(R.string.dashboard_expense),
                    CurrencyFormatter.formatDisplay(report.expense, displayCurrency, rate), pages.text);
            pages.line(context.getString(R.string.dashboard_balance),
                    CurrencyFormatter.formatDisplay(report.income - report.expense, displayCurrency, rate), pages.text);
            if (report.hiddenCount > 0) {
                pages.line(context.getString(R.string.report_pdf_hidden_note), null, pages.text);
            }

            pages.gap();
            pages.line(context.getString(R.string.report_insights), null, pages.heading);
            for (String insight : ReportInsights.describe(context, report, displayCurrency, rate)) {
                pages.paragraph(context.getString(R.string.report_bullet, insight), pages.text);
            }

            pages.gap();
            pages.line(context.getString(R.string.report_by_category), null, pages.heading);
            for (MonthReport.CategoryTotal category : report.expenseByCategory) {
                pages.line(category.name + " (" + Math.round(100.0 * category.total / report.expense) + "%)",
                        CurrencyFormatter.formatDisplay(category.total, displayCurrency, rate), pages.text);
            }

            pages.gap();
            pages.line(context.getString(R.string.report_pdf_transactions), null, pages.heading);
            DateTimeFormatter day = DateTimeFormatter.ofPattern("dd/MM").withZone(DateRanges.ZONE);
            for (ReportRow row : report.exported) {
                String left = day.format(Instant.ofEpochMilli(row.date)) + "   " + row.categoryName
                        + (row.note == null || row.note.isEmpty() ? "" : " - " + row.note);
                String sign = TransactionType.EXPENSE.equals(row.type) ? "-" : "+";
                pages.line(left, sign + CurrencyFormatter.formatDisplay(row.amountVnd, displayCurrency, rate), pages.text);
            }
            pages.finish();
            document.writeTo(out);
        } finally {
            document.close();
        }
    }

    /** A4 pages of left text and right-aligned amounts, starting a new page when one is full. */
    private static final class Pages {
        private static final int WIDTH = 595;
        private static final int HEIGHT = 842;
        private static final int MARGIN = 40;

        final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint heading = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final PdfDocument document;
        private PdfDocument.Page page;
        private float y;

        Pages(PdfDocument document) {
            this.document = document;
            text.setColor(Color.BLACK);
            text.setTextSize(10f);
            heading.setColor(Color.BLACK);
            heading.setTextSize(14f);
            heading.setTypeface(Typeface.DEFAULT_BOLD);
            start();
        }

        void line(String left, String right, Paint paint) {
            float height = paint.getFontSpacing();
            if (y + height > HEIGHT - MARGIN) {
                finish();
                start();
            }
            y += height;
            Canvas canvas = page.getCanvas();
            float rightWidth = right == null ? 0 : paint.measureText(right) + 12;
            float room = WIDTH - 2 * MARGIN - rightWidth;
            // Long notes are cut so they never run into the amount column.
            int fits = paint.breakText(left, true, room, null);
            canvas.drawText(fits < left.length() ? left.substring(0, Math.max(0, fits - 1)) + "…" : left,
                    MARGIN, y, paint);
            if (right != null) {
                canvas.drawText(right, WIDTH - MARGIN - paint.measureText(right), y, paint);
            }
        }

        /** Long text wrapped over as many lines as it needs, breaking at spaces. */
        void paragraph(String text, Paint paint) {
            String rest = text;
            while (!rest.isEmpty()) {
                int fits = paint.breakText(rest, true, WIDTH - 2 * MARGIN, null);
                int end = fits;
                if (fits < rest.length()) {
                    int space = rest.lastIndexOf(' ', fits);
                    end = space > 0 ? space : fits;
                }
                line(rest.substring(0, end), null, paint);
                rest = rest.substring(end).trim();
            }
        }

        void gap() {
            y += text.getFontSpacing();
        }

        void finish() {
            document.finishPage(page);
        }

        private void start() {
            page = document.startPage(new PdfDocument.PageInfo.Builder(WIDTH, HEIGHT,
                    document.getPages().size() + 1).create());
            y = MARGIN;
        }
    }
}
