package com.example.expensemanager.ui.budget;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.BudgetEntity;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.textfield.TextInputLayout;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Adds or edits one budget. A DialogFragment, so what was typed survives rotation. */
public class BudgetEditDialog extends DialogFragment {
    static final String TAG = "BudgetEditDialog";
    private static final String ARG_ID = "budget_id";
    private static final String ARG_CATEGORY = "category_id";
    private static final String ARG_LIMIT = "limit";
    private static final String ARG_MONTH = "month";
    private static final String STATE_CATEGORY = "selected_category";

    /** Parallel to the spinner items; null (the first item) is the whole-month budget. */
    private final List<String> categoryIds = new ArrayList<>();
    @Nullable
    private String selectedCategoryId;

    static BudgetEditDialog newInstance(@Nullable BudgetProgress existing, YearMonth month) {
        Bundle args = new Bundle();
        args.putString(ARG_MONTH, month.toString());
        if (existing != null) {
            args.putString(ARG_ID, existing.budget.id);
            args.putString(ARG_CATEGORY, existing.budget.categoryId);
            args.putLong(ARG_LIMIT, existing.budget.limitAmount);
            args.putString(ARG_MONTH, existing.budget.month);
        }
        BudgetEditDialog dialog = new BudgetEditDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle args = requireArguments();
        selectedCategoryId = savedInstanceState != null
                ? savedInstanceState.getString(STATE_CATEGORY) : args.getString(ARG_CATEGORY);
        BudgetViewModel viewModel = new ViewModelProvider(requireActivity()).get(BudgetViewModel.class);

        View view = getLayoutInflater().inflate(R.layout.dialog_budget, null);
        Spinner spinner = view.findViewById(R.id.spinnerBudgetCategory);
        TextInputLayout limitLayout = view.findViewById(R.id.layoutBudgetLimit);
        EditText limitInput = view.findViewById(R.id.edtBudgetLimit);
        if (savedInstanceState == null && args.containsKey(ARG_LIMIT)) {
            limitInput.setText(String.valueOf(args.getLong(ARG_LIMIT)));
        }

        ArrayAdapter<String> names = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, new ArrayList<>());
        spinner.setAdapter(names);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View item, int position, long id) {
                selectedCategoryId = categoryIds.get(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        viewModel.getExpenseCategories().observe(this, categories -> {
            String keep = selectedCategoryId;
            categoryIds.clear();
            names.clear();
            categoryIds.add(null);
            names.add(getString(R.string.budget_whole_month));
            for (CategoryEntity category : categories) {
                categoryIds.add(category.id);
                names.add(category.name);
            }
            int index = Math.max(0, categoryIds.indexOf(keep)); // a deleted category falls back to the whole month
            spinner.setSelection(index);
            selectedCategoryId = categoryIds.get(index);
        });

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(args.containsKey(ARG_ID) ? R.string.budget_edit : R.string.budget_add)
                .setView(view)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        // Set on show instead of in setPositiveButton, so a wrong amount keeps the dialog open.
        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            long limit = MoneyUtils.parseVnd(limitInput.getText().toString());
            if (limit <= 0) {
                limitLayout.setError(getString(R.string.budget_limit_invalid));
                return;
            }
            limitLayout.setError(null);
            button.setEnabled(false); // one save per tap
            Context appContext = requireContext().getApplicationContext();
            viewModel.save(args.getString(ARG_ID), args.getString(ARG_MONTH), selectedCategoryId, limit,
                    new RepositoryCallback<BudgetEntity>() {
                        @Override
                        public void onSuccess(BudgetEntity result) {
                            Toast.makeText(appContext, R.string.budget_saved, Toast.LENGTH_SHORT).show();
                            if (isAdded()) {
                                dismiss();
                            }
                        }

                        @Override
                        public void onError(Exception error) {
                            if (isAdded()) {
                                button.setEnabled(true);
                                limitLayout.setError(error.getMessage());
                            } else {
                                Toast.makeText(appContext, error.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        }
                    });
        }));
        return dialog;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CATEGORY, selectedCategoryId);
    }
}
