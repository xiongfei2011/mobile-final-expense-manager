package com.example.expensemanager.ui.common;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.expensemanager.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

public final class ListSheet {
    private ListSheet() {
    }

    public static final class Row {
        final String title;
        final String detail;
        final String amount;
        @ColorRes
        final int amountColor;

        public Row(String title, @Nullable String detail, @Nullable String amount, @ColorRes int amountColor) {
            this.title = title;
            this.detail = detail;
            this.amount = amount;
            this.amountColor = amountColor;
        }
    }

    public static void menu(Context context, @Nullable CharSequence title, String[] items, IntConsumer onClick) {
        List<Row> rows = new ArrayList<>();
        for (String item : items) {
            rows.add(new Row(item, null, null, 0));
        }
        show(context, title, null, "", rows, onClick);
    }

    @SuppressLint("InflateParams")
    public static void show(Context context, @Nullable CharSequence title, @Nullable CharSequence hint,
                            CharSequence empty, List<Row> rows, @Nullable IntConsumer onClick) {
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        LayoutInflater inflater = LayoutInflater.from(context);
        View view = inflater.inflate(R.layout.bottom_sheet_list, null, false);
        bind(view.findViewById(R.id.tvListTitle), title == null ? null : title.toString());
        TextView hintView = view.findViewById(R.id.tvListHint);
        CharSequence shownHint = rows.isEmpty() ? empty : hint;
        if (shownHint != null) {
            hintView.setText(shownHint);
            hintView.setVisibility(View.VISIBLE);
        }
        ViewGroup list = view.findViewById(R.id.listRows);
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            View item = inflater.inflate(R.layout.item_list_row, list, false);
            ((TextView) item.findViewById(R.id.tvRowTitle)).setText(row.title);
            bind(item.findViewById(R.id.tvRowDetail), row.detail);
            TextView amount = item.findViewById(R.id.tvRowAmount);
            bind(amount, row.amount);
            if (row.amountColor != 0) {
                amount.setTextColor(ContextCompat.getColor(context, row.amountColor));
            }
            if (onClick != null) {
                int position = i;
                item.setOnClickListener(v -> {
                    sheet.dismiss();
                    onClick.accept(position);
                });
            }
            list.addView(item);
        }
        sheet.setContentView(view);
        sheet.show();
    }

    private static void bind(TextView view, @Nullable String text) {
        view.setText(text);
        view.setVisibility(text == null || text.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
