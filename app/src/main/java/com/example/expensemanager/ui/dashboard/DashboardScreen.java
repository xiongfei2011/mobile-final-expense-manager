package com.example.expensemanager.ui.dashboard;

import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.model.TransactionWithDetails;
import com.example.expensemanager.data.repository.ExchangeRateRepository;
import com.example.expensemanager.ui.budget.BudgetAdapter;
import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.ui.navigation.Screen;
import com.example.expensemanager.ui.settings.AppSettings;
import com.example.expensemanager.ui.tag.TagViewModel;
import com.example.expensemanager.ui.transaction.AddEditTransactionActivity;
import com.example.expensemanager.ui.transaction.TransactionAdapter;
import com.example.expensemanager.ui.transaction.TransactionDetailBottomSheet;
import com.example.expensemanager.util.CurrencyFormatter;

import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The Overview tab. Created once in MainActivity.onCreate; {@link #bind} runs each time the tab's
 * layout is inflated and {@link #unbind} before it is removed.
 */
public class DashboardScreen {
    private final AppCompatActivity activity;
    private final DashboardViewModel viewModel;
    private final Consumer<Screen> navigate;
    private final BudgetAdapter budgetAdapter = new BudgetAdapter(null, null);
    private final TransactionAdapter transactionAdapter;
    private Map<String, ExchangeRateEntity> ratesByCurrency = new HashMap<>();
    @Nullable
    private View root;
    @Nullable
    private List<BudgetProgress> warnedBudgets;
    @Nullable
    private List<TransactionWithDetails> recent;

    public DashboardScreen(AppCompatActivity activity, Consumer<Screen> navigate) {
        this.activity = activity;
        this.navigate = navigate;
        viewModel = new ViewModelProvider(activity).get(DashboardViewModel.class);
        TagViewModel tagViewModel = new ViewModelProvider(activity).get(TagViewModel.class);
        transactionAdapter = new TransactionAdapter(tagViewModel::detachTagFromTransaction,
                item -> TransactionDetailBottomSheet.newInstance(item.transaction.id)
                        .show(activity.getSupportFragmentManager(), "TransactionDetail"));

        viewModel.getIncome().observe(activity, value -> renderTotals());
        viewModel.getExpense().observe(activity, value -> renderTotals());
        viewModel.getBudgetsNeedingAttention().observe(activity, list -> {
            warnedBudgets = list;
            budgetAdapter.submitList(list);
            renderSections();
        });
        viewModel.getRecentTransactions().observe(activity, list -> {
            recent = list;
            transactionAdapter.submitList(list);
            renderSections();
        });
        ExchangeRateRepository.getInstance(activity).observeAll().observe(activity, rates -> {
            ratesByCurrency = ExchangeRateRepository.toMap(rates);
            renderTotals();
        });
    }

    public void bind(View screenRoot) {
        root = screenRoot;
        RecyclerView budgets = root.findViewById(R.id.rvDashboardBudgets);
        budgets.setLayoutManager(new LinearLayoutManager(activity));
        budgets.setAdapter(budgetAdapter);
        RecyclerView transactions = root.findViewById(R.id.rvDashboardTransactions);
        transactions.setLayoutManager(new LinearLayoutManager(activity));
        transactions.setAdapter(transactionAdapter);

        YearMonth month = viewModel.getMonth();
        ((TextView) root.findViewById(R.id.dashboard_month)).setText(
                activity.getString(R.string.budget_month_label, month.getMonthValue(), month.getYear()));
        root.findViewById(R.id.dashboard_budget_all).setOnClickListener(v -> navigate.accept(Screen.BUDGET));
        root.findViewById(R.id.dashboard_transactions_all).setOnClickListener(v -> navigate.accept(Screen.TRANSACTION));
        root.findViewById(R.id.fabDashboardAddTransaction).setOnClickListener(v ->
                activity.startActivity(new Intent(activity, AddEditTransactionActivity.class)));
        renderTotals();
        renderSections();
    }

    public void unbind() {
        if (root != null) {
            // The adapters outlive the layout, so they must not keep the removed lists alive.
            ((RecyclerView) root.findViewById(R.id.rvDashboardBudgets)).setAdapter(null);
            ((RecyclerView) root.findViewById(R.id.rvDashboardTransactions)).setAdapter(null);
            root = null;
        }
    }

    private void renderTotals() {
        String displayCurrency = AppSettings.displayCurrency(activity);
        ExchangeRateEntity rate = ratesByCurrency.get(displayCurrency);
        budgetAdapter.setDisplayCurrency(displayCurrency, rate);
        if (root == null) {
            return;
        }
        long income = valueOf(viewModel.getIncome().getValue());
        long expense = valueOf(viewModel.getExpense().getValue());
        long balance = income - expense;
        ((TextView) root.findViewById(R.id.dashboard_income)).setText(
                CurrencyFormatter.formatDisplay(income, displayCurrency, rate));
        ((TextView) root.findViewById(R.id.dashboard_expense)).setText(
                CurrencyFormatter.formatDisplay(expense, displayCurrency, rate));
        TextView balanceView = root.findViewById(R.id.dashboard_balance);
        balanceView.setText(CurrencyFormatter.formatDisplay(balance, displayCurrency, rate));
        balanceView.setTextColor(ContextCompat.getColor(activity, balance < 0 ? R.color.expense : R.color.on_surface));

        TextView currencyNote = root.findViewById(R.id.dashboard_currency_note);
        String note = AppSettings.displayCurrencyNote(activity, displayCurrency, rate);
        currencyNote.setVisibility(note == null ? View.GONE : View.VISIBLE);
        currencyNote.setText(note);
    }

    private void renderSections() {
        if (root == null) {
            return;
        }
        boolean hasWarnings = warnedBudgets != null && !warnedBudgets.isEmpty();
        root.findViewById(R.id.dashboard_budget_section).setVisibility(hasWarnings ? View.VISIBLE : View.GONE);

        boolean empty = recent != null && recent.isEmpty();
        root.findViewById(R.id.rvDashboardTransactions).setVisibility(empty ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.dashboard_transactions_all).setVisibility(empty ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.dashboard_empty_card).setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            ((UiStateView) root.findViewById(R.id.dashboard_state)).showEmpty(
                    activity.getString(R.string.empty_dashboard_title),
                    activity.getString(R.string.empty_dashboard_message));
        }
    }

    private static long valueOf(@Nullable Long amount) {
        return amount == null ? 0 : amount; // null until Room's first result arrives
    }
}
