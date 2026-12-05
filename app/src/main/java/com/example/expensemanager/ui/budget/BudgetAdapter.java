package com.example.expensemanager.ui.budget;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.DateRanges;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.LocalDate;
import java.util.Objects;
import java.util.function.Consumer;

public class BudgetAdapter extends ListAdapter<BudgetProgress, BudgetAdapter.BudgetViewHolder> {
    @Nullable
    private final Consumer<BudgetProgress> onEdit;
    @Nullable
    private final Consumer<BudgetProgress> onDelete;
    private String displayCurrency = MoneyUtils.VND;
    @Nullable
    private ExchangeRateEntity displayRate;

    public BudgetAdapter(@Nullable Consumer<BudgetProgress> onEdit, @Nullable Consumer<BudgetProgress> onDelete) {
        super(DIFF_CALLBACK);
        this.onEdit = onEdit;
        this.onDelete = onDelete;
    }

    public void setDisplayCurrency(String currency, @Nullable ExchangeRateEntity rate) {
        boolean sameCurrency = displayCurrency.equals(currency);
        String oldRate = displayRate != null ? displayRate.rateToVnd : null;
        String newRate = rate != null ? rate.rateToVnd : null;
        if (sameCurrency && Objects.equals(oldRate, newRate)) {
            return;
        }
        this.displayCurrency = currency;
        this.displayRate = rate;
        notifyDataSetChanged();
    }

    private static final DiffUtil.ItemCallback<BudgetProgress> DIFF_CALLBACK = new DiffUtil.ItemCallback<BudgetProgress>() {
        @Override
        public boolean areItemsTheSame(@NonNull BudgetProgress oldItem, @NonNull BudgetProgress newItem) {
            return oldItem.budget.id.equals(newItem.budget.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull BudgetProgress oldItem, @NonNull BudgetProgress newItem) {
            return oldItem.spent == newItem.spent
                    && oldItem.budget.limitAmount == newItem.budget.limitAmount
                    && Objects.equals(oldItem.categoryName, newItem.categoryName);
        }
    };

    @NonNull
    @Override
    public BudgetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_budget, parent, false);
        return new BudgetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BudgetViewHolder holder, int position) {
        holder.bind(getItem(position), onEdit, onDelete, displayCurrency, displayRate);
    }

    /** The budget's name, with the whole-month budget named in the user's language. */
    static String nameOf(Context context, BudgetProgress progress) {
        return progress.categoryName != null ? progress.categoryName : context.getString(R.string.budget_whole_month);
    }

    /** How to stay within the budget for the rest of this month; null for other months. */
    @Nullable
    static String adviceOf(Context context, BudgetProgress progress) {
        return adviceOf(context, progress, MoneyUtils.VND, null);
    }

    @Nullable
    static String adviceOf(Context context, BudgetProgress progress,
                           String displayCurrency, @Nullable ExchangeRateEntity rate) {
        long perDay = progress.dailyAllowance(LocalDate.now(DateRanges.ZONE));
        if (perDay < 0) {
            return null;
        }
        return perDay == 0 ? context.getString(R.string.budget_advice_stop)
                : context.getString(R.string.budget_advice_daily,
                CurrencyFormatter.formatDisplay(perDay, displayCurrency, rate));
    }

    static class BudgetViewHolder extends RecyclerView.ViewHolder {
        private final TextView name;
        private final TextView percent;
        private final LinearProgressIndicator bar;
        private final TextView spent;
        private final TextView remaining;
        private final TextView advice;
        private final View edit;
        private final View delete;

        BudgetViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvBudgetName);
            percent = itemView.findViewById(R.id.tvBudgetPercent);
            bar = itemView.findViewById(R.id.progressBudget);
            spent = itemView.findViewById(R.id.tvBudgetSpent);
            remaining = itemView.findViewById(R.id.tvBudgetRemaining);
            advice = itemView.findViewById(R.id.tvBudgetAdvice);
            edit = itemView.findViewById(R.id.btnEditBudget);
            delete = itemView.findViewById(R.id.btnDeleteBudget);
        }

        void bind(BudgetProgress item, @Nullable Consumer<BudgetProgress> onEdit,
                  @Nullable Consumer<BudgetProgress> onDelete,
                  String displayCurrency, @Nullable ExchangeRateEntity rate) {
            Context context = itemView.getContext();
            int usedPercent = item.percent();
            // Below the warning line the bar follows the accent colour picked in Settings.
            int color = usedPercent >= 100 ? ContextCompat.getColor(context, R.color.expense)
                    : usedPercent >= BudgetProgress.WARNING_PERCENT ? ContextCompat.getColor(context, R.color.warning)
                    : MaterialColors.getColor(itemView, androidx.appcompat.R.attr.colorPrimary);

            name.setText(nameOf(context, item));
            percent.setText(context.getString(R.string.budget_percent, usedPercent));
            percent.setTextColor(color);
            bar.setProgress(Math.min(usedPercent, 100));
            bar.setIndicatorColor(color);
            spent.setText(context.getString(R.string.budget_spent_of_limit,
                    CurrencyFormatter.formatDisplay(item.spent, displayCurrency, rate),
                    CurrencyFormatter.formatDisplay(item.budget.limitAmount, displayCurrency, rate)));
            remaining.setText(context.getString(R.string.budget_remaining,
                    CurrencyFormatter.formatDisplay(item.remaining(), displayCurrency, rate)));
            remaining.setTextColor(item.remaining() < 0 ? color
                    : ContextCompat.getColor(context, R.color.on_surface));
            String adviceText = adviceOf(context, item, displayCurrency, rate);
            advice.setText(adviceText);
            advice.setVisibility(adviceText == null ? View.GONE : View.VISIBLE);

            // Null actions (the read-only list on the overview) hide their buttons.
            edit.setVisibility(onEdit == null ? View.GONE : View.VISIBLE);
            delete.setVisibility(onDelete == null ? View.GONE : View.VISIBLE);
            edit.setOnClickListener(onEdit == null ? null : v -> onEdit.accept(item));
            delete.setOnClickListener(onDelete == null ? null : v -> onDelete.accept(item));
        }
    }
}
