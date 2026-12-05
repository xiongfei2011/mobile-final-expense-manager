package com.example.expensemanager.ui.budget;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.repository.ExchangeRateRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.ui.settings.AppSettings;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BudgetScreen {
    private final AppCompatActivity activity;
    private final BudgetViewModel viewModel;
    private final BudgetAdapter adapter;
    private final ActivityResultLauncher<String> notificationPermission;
    private Map<String, ExchangeRateEntity> ratesByCurrency = new HashMap<>();
    @Nullable
    private View root;
    @Nullable
    private List<BudgetProgress> budgets;

    public BudgetScreen(AppCompatActivity activity) {
        this.activity = activity;
        viewModel = new ViewModelProvider(activity).get(BudgetViewModel.class);
        adapter = new BudgetAdapter(this::openEditor, this::confirmDelete);
        notificationPermission = activity.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> { });
        viewModel.getBudgets().observe(activity, list -> {
            budgets = list;
            adapter.submitList(list);
            render();
        });
        viewModel.getMonth().observe(activity, month -> render());
        ExchangeRateRepository.getInstance(activity).observeAll().observe(activity, rates -> {
            ratesByCurrency = ExchangeRateRepository.toMap(rates);
            applyDisplayCurrency();
        });
    }

    public void bind(View screenRoot) {
        root = screenRoot;
        applyDisplayCurrency();
        RecyclerView list = root.findViewById(R.id.rvBudgets);
        list.setLayoutManager(new LinearLayoutManager(activity));
        list.setAdapter(adapter);
        root.findViewById(R.id.budget_previous_month).setOnClickListener(v -> viewModel.moveMonth(-1));
        root.findViewById(R.id.budget_next_month).setOnClickListener(v -> viewModel.moveMonth(1));
        root.findViewById(R.id.fabAddBudget).setOnClickListener(v -> {
            askForNotifications();
            openEditor(null);
        });
        render();
    }

    private void applyDisplayCurrency() {
        String currency = AppSettings.displayCurrency(activity);
        adapter.setDisplayCurrency(currency, ratesByCurrency.get(currency));
    }

    public void unbind() {
        if (root != null) {
            ((RecyclerView) root.findViewById(R.id.rvBudgets)).setAdapter(null);
            root = null;
        }
    }

    private void render() {
        if (root == null) {
            return;
        }
        YearMonth month = viewModel.getMonthValue();
        ((TextView) root.findViewById(R.id.budget_month)).setText(
                activity.getString(R.string.budget_month_label, month.getMonthValue(), month.getYear()));
        boolean empty = budgets != null && budgets.isEmpty();
        root.findViewById(R.id.budget_empty_card).setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            ((UiStateView) root.findViewById(R.id.budget_state)).showEmpty(
                    activity.getString(R.string.empty_budget_title),
                    activity.getString(R.string.empty_budget_message));
        }
    }

    private void openEditor(@Nullable BudgetProgress existing) {
        BudgetEditDialog.newInstance(existing, viewModel.getMonthValue())
                .show(activity.getSupportFragmentManager(), BudgetEditDialog.TAG);
    }

    private void confirmDelete(BudgetProgress progress) {
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.budget_delete_title)
                .setMessage(activity.getString(R.string.budget_delete_message,
                        BudgetAdapter.nameOf(activity, progress)))
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        viewModel.delete(progress.budget.id, new RepositoryCallback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                toast(activity.getString(R.string.budget_deleted));
                            }

                            @Override
                            public void onError(Exception error) {
                                toast(error.getMessage());
                            }
                        }))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void toast(String message) {
        Toast.makeText(activity.getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    private void askForNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }
}
