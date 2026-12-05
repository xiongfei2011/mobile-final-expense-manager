package com.example.expensemanager.ui.report;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.repository.ExchangeRateRepository;
import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.ui.settings.AppSettings;
import com.example.expensemanager.util.MoneyUtils;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputLayout;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Report tab. Created once in MainActivity.onCreate; {@link #bind} runs each time the tab's
 * layout is inflated and {@link #unbind} before it is removed.
 */
public class ReportScreen {
    private static final float GROUP_SPACE = 0.2f;
    private static final float BAR_SPACE = 0.04f;
    private static final float BAR_WIDTH = 0.36f; // (0.36 + 0.04) * 2 + 0.2 = one month per x unit

    private final AppCompatActivity activity;
    private final ReportViewModel viewModel;
    private Map<String, ExchangeRateEntity> ratesByCurrency = new HashMap<>();
    @Nullable
    private View root;

    public ReportScreen(AppCompatActivity activity) {
        this.activity = activity;
        viewModel = new ViewModelProvider(activity).get(ReportViewModel.class);
        viewModel.getReport().observe(activity, report -> render());
        viewModel.getMonth().observe(activity, month -> render());
        ExchangeRateRepository.getInstance(activity).observeAll().observe(activity, rates -> {
            ratesByCurrency = ExchangeRateRepository.toMap(rates);
            render();
        });
    }

    public void bind(View screenRoot) {
        root = screenRoot;
        root.findViewById(R.id.report_previous_month).setOnClickListener(v -> viewModel.moveMonth(-1));
        root.findViewById(R.id.report_next_month).setOnClickListener(v -> viewModel.moveMonth(1));
        root.findViewById(R.id.report_export_csv).setOnClickListener(v -> export(false));
        root.findViewById(R.id.report_export_pdf).setOnClickListener(v -> export(true));
        root.findViewById(R.id.report_plan_edit).setOnClickListener(v -> editPlan());
        MaterialButtonToggleGroup period = root.findViewById(R.id.report_period);
        period.check(viewModel.isWeekly() ? R.id.report_period_week : R.id.report_period_day);
        period.addOnButtonCheckedListener((group, buttonId, checked) -> {
            if (checked) {
                viewModel.setWeekly(buttonId == R.id.report_period_week);
                render();
            }
        });
        render();
    }

    public void unbind() {
        root = null;
    }

    private void export(boolean pdf) {
        MonthReport report = viewModel.getReport().getValue();
        if (report != null) {
            String displayCurrency = AppSettings.displayCurrency(activity);
            ReportExporter.share(activity, report, pdf, displayCurrency, ratesByCurrency.get(displayCurrency));
        }
    }

    private void render() {
        if (root == null) {
            return;
        }
        YearMonth month = viewModel.getMonth().getValue();
        ((TextView) root.findViewById(R.id.report_month)).setText(
                activity.getString(R.string.budget_month_label, month.getMonthValue(), month.getYear()));
        MonthReport report = viewModel.getReport().getValue();
        // Until Room answers for the newly chosen month, keep showing nothing rather than the old month.
        if (report == null || !report.month.equals(month)) {
            return;
        }
        String displayCurrency = AppSettings.displayCurrency(activity);
        ExchangeRateEntity rate = ratesByCurrency.get(displayCurrency);
        String effectiveCurrency = !MoneyUtils.VND.equals(displayCurrency) && rate != null
                ? displayCurrency : MoneyUtils.VND;

        TextView currencyNote = root.findViewById(R.id.report_currency_note);
        String note = AppSettings.displayCurrencyNote(activity, displayCurrency, rate);
        currencyNote.setVisibility(note == null ? View.GONE : View.VISIBLE);
        currencyNote.setText(note);

        long balance = report.income - report.expense;
        ((TextView) root.findViewById(R.id.report_income)).setText(
                MoneyUtils.formatDisplay(report.income, displayCurrency, rate));
        ((TextView) root.findViewById(R.id.report_expense)).setText(
                MoneyUtils.formatDisplay(report.expense, displayCurrency, rate));
        TextView balanceView = root.findViewById(R.id.report_balance);
        balanceView.setText(MoneyUtils.formatDisplay(balance, displayCurrency, rate));
        balanceView.setTextColor(color(balance < 0 ? R.color.expense : R.color.on_surface));

        boolean empty = report.isEmpty();
        root.findViewById(R.id.report_content).setVisibility(empty ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.report_empty_card).setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            ((UiStateView) root.findViewById(R.id.report_state)).showEmpty(
                    activity.getString(R.string.empty_report_title),
                    activity.getString(R.string.empty_report_message));
        } else {
            List<String> bullets = new ArrayList<>();
            for (String insight : ReportInsights.describe(activity, report, displayCurrency, rate)) {
                bullets.add(activity.getString(R.string.report_bullet, insight));
            }
            ((TextView) root.findViewById(R.id.report_insights)).setText(
                    String.join(System.lineSeparator(), bullets));
            renderPlan(report.plan(AppSettings.incomePlan(activity)), displayCurrency, rate);
            renderCategories(root.findViewById(R.id.report_category_chart), report, displayCurrency, rate);
            renderSpending(root.findViewById(R.id.report_daily_chart), report, viewModel.isWeekly(),
                    effectiveCurrency, rate);
        }
        renderMonths(root.findViewById(R.id.report_month_chart), report, effectiveCurrency, rate);
    }

    private void renderPlan(IncomePlan plan, String displayCurrency, @Nullable ExchangeRateEntity rate) {
        int[] percents = plan.percents;
        ((TextView) root.findViewById(R.id.report_plan_title)).setText(
                activity.getString(R.string.plan_title, percents[0], percents[1], percents[2]));
        List<String> lines = new ArrayList<>();
        if (plan.income <= 0) {
            lines.add(activity.getString(R.string.plan_no_income));
        } else {
            int[] names = {R.string.plan_needs, R.string.plan_wants, R.string.plan_savings};
            List<String> advice = new ArrayList<>();
            for (int group = IncomePlan.NEEDS; group <= IncomePlan.SAVINGS; group++) {
                String name = activity.getString(names[group]);
                lines.add(activity.getString(R.string.report_bullet, activity.getString(R.string.plan_line, name,
                        percents[group],
                        MoneyUtils.formatDisplay(plan.target(group), displayCurrency, rate),
                        MoneyUtils.formatDisplay(plan.actual(group), displayCurrency, rate))));
                long over = plan.overBy(group);
                if (over > 0) {
                    String money = MoneyUtils.formatDisplay(over, displayCurrency, rate);
                    advice.add(group == IncomePlan.SAVINGS
                            ? activity.getString(R.string.plan_saving_short, money)
                            : activity.getString(R.string.plan_over, name, money));
                }
            }
            if (advice.isEmpty()) {
                advice.add(activity.getString(R.string.plan_on_track));
            }
            lines.addAll(advice);
        }
        ((TextView) root.findViewById(R.id.report_plan)).setText(String.join(System.lineSeparator(), lines));
    }

    /** Three shares that must add up to 100; the neutral button puts back 50/30/20. */
    private void editPlan() {
        View form = LayoutInflater.from(activity).inflate(R.layout.dialog_income_plan, null);
        EditText[] fields = {form.findViewById(R.id.edtPlanNeeds), form.findViewById(R.id.edtPlanWants),
                form.findViewById(R.id.edtPlanSavings)};
        int[] current = AppSettings.incomePlan(activity);
        for (int i = 0; i < fields.length; i++) {
            fields[i].setText(String.valueOf(current[i]));
        }
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.plan_dialog_title)
                .setView(form)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .setNeutralButton(R.string.plan_reset, (d, which) -> {
                    AppSettings.setIncomePlan(activity, IncomePlan.RULE_50_30_20);
                    render();
                })
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int[] percents = new int[fields.length];
            for (int i = 0; i < fields.length; i++) {
                String text = fields[i].getText().toString().trim();
                percents[i] = text.isEmpty() ? -1 : Integer.parseInt(text);
            }
            TextInputLayout first = form.findViewById(R.id.layoutPlanNeeds);
            if (!IncomePlan.isValid(percents)) {
                first.setError(activity.getString(R.string.plan_invalid));
                return;
            }
            AppSettings.setIncomePlan(activity, percents);
            dialog.dismiss();
            render();
        }));
        dialog.show();
    }

    private void renderCategories(PieChart chart, MonthReport report,
                                  String displayCurrency, @Nullable ExchangeRateEntity rate) {
        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        for (MonthReport.CategoryTotal category : report.expenseByCategory) {
            entries.add(new PieEntry(category.total,
                    category.name + "  " + MoneyUtils.formatDisplay(category.total, displayCurrency, rate)));
            colors.add(parseColor(category.color));
        }
        PieDataSet set = new PieDataSet(entries, "");
        set.setColors(colors);
        set.setSliceSpace(2f);
        set.setValueTextColor(Color.WHITE);
        set.setValueTextSize(11f);
        PieData data = new PieData(set);
        data.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float percent) {
                return percent < 5 ? "" : Math.round(percent) + "%"; // small slices stay readable in the legend
            }
        });
        chart.setUsePercentValues(true);
        chart.setDrawEntryLabels(false);
        chart.setHoleColor(Color.TRANSPARENT);
        chart.setTransparentCircleAlpha(0); // the default light ring looks like a stray border on dark mode
        chart.setCenterText(MoneyUtils.formatDisplay(report.expense, displayCurrency, rate));
        chart.setCenterTextColor(color(R.color.on_surface));
        chart.setCenterTextSize(16f);
        chart.getDescription().setEnabled(false);
        Legend legend = chart.getLegend();
        // Horizontal and wrapped: only then does the chart keep room under the pie; a vertical legend overlaps it.
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.LEFT);
        legend.setWordWrapEnabled(true);
        legend.setXEntrySpace(16f);
        legend.setYEntrySpace(6f);
        legend.setDrawInside(false);
        legend.setTextColor(color(R.color.on_surface));
        legend.setTextSize(12f);
        chart.setData(data);
        chart.invalidate();
    }

    private void renderSpending(BarChart chart, MonthReport report, boolean weekly,
                                String effectiveCurrency, @Nullable ExchangeRateEntity rate) {
        long[] totals = weekly ? report.weeklyExpense : report.dailyExpense;
        int days = report.dailyExpense.length;
        List<BarEntry> entries = new ArrayList<>();
        String[] labels = new String[totals.length];
        for (int i = 0; i < totals.length; i++) {
            entries.add(new BarEntry(i, chartAmount(totals[i], effectiveCurrency, rate)));
            labels[i] = weekly
                    ? activity.getString(R.string.report_week_range, i * 7 + 1, Math.min(i * 7 + 7, days))
                    : String.valueOf(i + 1);
        }
        BarDataSet set = new BarDataSet(entries, activity.getString(R.string.dashboard_expense));
        set.setColor(color(R.color.expense));
        set.setDrawValues(false);
        BarData data = new BarData(set);
        data.setBarWidth(weekly ? 0.5f : 0.7f);
        styleAxes(chart, effectiveCurrency);
        chart.getXAxis().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = Math.round(value);
                return index >= 0 && index < labels.length ? labels[index] : "";
            }
        });
        chart.getLegend().setEnabled(false);
        chart.setData(data);
        chart.invalidate();
    }

    private void renderMonths(BarChart chart, MonthReport report,
                              String effectiveCurrency, @Nullable ExchangeRateEntity rate) {
        List<BarEntry> income = new ArrayList<>();
        List<BarEntry> expense = new ArrayList<>();
        String[] labels = new String[report.comparedMonths.length];
        for (int i = 0; i < labels.length; i++) {
            income.add(new BarEntry(i, chartAmount(report.comparedIncome[i], effectiveCurrency, rate)));
            expense.add(new BarEntry(i, chartAmount(report.comparedExpense[i], effectiveCurrency, rate)));
            YearMonth month = report.comparedMonths[i];
            labels[i] = activity.getString(R.string.report_month_short, month.getMonthValue(), month.getYear() % 100);
        }
        BarDataSet incomeSet = new BarDataSet(income, activity.getString(R.string.dashboard_income));
        incomeSet.setColor(color(R.color.income));
        incomeSet.setDrawValues(false);
        BarDataSet expenseSet = new BarDataSet(expense, activity.getString(R.string.dashboard_expense));
        expenseSet.setColor(color(R.color.expense));
        expenseSet.setDrawValues(false);
        BarData data = new BarData(incomeSet, expenseSet);
        data.setBarWidth(BAR_WIDTH);
        styleAxes(chart, effectiveCurrency);
        XAxis x = chart.getXAxis();
        x.setCenterAxisLabels(true);
        x.setAxisMinimum(0);
        x.setAxisMaximum(labels.length);
        x.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                // Centred labels sit at 0.5, 1.5, ...: the bar group they belong to is the floor.
                int index = (int) Math.floor(value);
                return index >= 0 && index < labels.length ? labels[index] : "";
            }
        });
        chart.getLegend().setTextColor(color(R.color.on_surface));
        chart.setData(data);
        chart.groupBars(0, GROUP_SPACE, BAR_SPACE);
        chart.invalidate();
    }

    private void styleAxes(BarChart chart, String effectiveCurrency) {
        int textColor = color(R.color.on_surface_variant);
        chart.getDescription().setEnabled(false);
        chart.setScaleEnabled(false);
        chart.getAxisRight().setEnabled(false);
        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setGranularity(1f);
        x.setDrawGridLines(false);
        x.setTextColor(textColor);
        chart.getAxisLeft().setAxisMinimum(0);
        chart.getAxisLeft().setTextColor(textColor);
        chart.getAxisLeft().setGridColor(color(R.color.outline_variant));
        chart.getAxisLeft().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return shortAmount(value, effectiveCurrency);
            }
        });
    }

    private static float chartAmount(long amountVnd, String currency, @Nullable ExchangeRateEntity rate) {
        if (MoneyUtils.VND.equals(currency) || rate == null) {
            return amountVnd;
        }
        try {
            return MoneyUtils.vndToDisplay(amountVnd, currency, rate.rateToVnd).floatValue();
        } catch (IllegalArgumentException invalid) {
            return amountVnd;
        }
    }

    /** Axis labels must fit in a few characters: 1.500.000 becomes "1,5tr" (VND) or "1,5k" (other). */
    static String shortAmount(float value, String currency) {
        DecimalFormat format = new DecimalFormat("#.#", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi")));
        if (MoneyUtils.VND.equals(currency) && value >= 1_000_000) {
            return format.format(value / 1_000_000) + "tr";
        }
        if (value >= 1_000) {
            return format.format(value / 1_000) + "k";
        }
        return format.format(value);
    }

    private int color(int colorRes) {
        return ContextCompat.getColor(activity, colorRes);
    }

    private int parseColor(String hex) {
        try {
            return Color.parseColor(hex);
        } catch (IllegalArgumentException | NullPointerException e) {
            return color(R.color.outline); // a category saved without a valid colour still gets a slice
        }
    }
}
