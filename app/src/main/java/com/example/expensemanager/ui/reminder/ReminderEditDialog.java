package com.example.expensemanager.ui.reminder;

import android.app.DatePickerDialog;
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

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.ReminderEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.repository.CategoryRepository;
import com.example.expensemanager.data.repository.ReminderRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.debt.DebtScreen;
import com.example.expensemanager.util.DateRanges;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Adds or edits one payment reminder. A DialogFragment, so what was typed survives rotation. */
public class ReminderEditDialog extends DialogFragment {
    static final String TAG = "ReminderEditDialog";
    private static final String ARG_ID = "id";
    private static final String ARG_TITLE = "title";
    private static final String ARG_TYPE = "type";
    private static final String ARG_AMOUNT = "amount";
    private static final String ARG_CATEGORY = "category";
    private static final String ARG_DUE = "due";
    private static final String ARG_REPEAT = "repeat";
    private static final String STATE_CATEGORY = "selected_category";
    private static final String DEFAULT_CATEGORY = "sys_bills";

    /** Parallel to the category spinner items. */
    private final List<String> categoryIds = new ArrayList<>();
    @Nullable
    private String selectedCategoryId;

    static ReminderEditDialog newInstance(@Nullable ReminderEntity existing) {
        Bundle args = new Bundle();
        if (existing != null) {
            args.putString(ARG_ID, existing.id);
            args.putString(ARG_TITLE, existing.title);
            args.putString(ARG_TYPE, existing.type);
            if (existing.amount != null) {
                args.putLong(ARG_AMOUNT, existing.amount);
            }
            args.putString(ARG_CATEGORY, existing.categoryId);
            args.putString(ARG_DUE, existing.dueDate);
            args.putString(ARG_REPEAT, existing.repeat);
        }
        ReminderEditDialog dialog = new ReminderEditDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle args = requireArguments();
        selectedCategoryId = savedInstanceState != null ? savedInstanceState.getString(STATE_CATEGORY)
                : args.getString(ARG_CATEGORY, args.containsKey(ARG_ID) ? null : DEFAULT_CATEGORY);
        View view = getLayoutInflater().inflate(R.layout.dialog_reminder, null);
        TextInputLayout titleLayout = view.findViewById(R.id.layoutReminderTitle);
        TextInputLayout amountLayout = view.findViewById(R.id.layoutReminderAmount);
        EditText title = view.findViewById(R.id.edtReminderTitle);
        Spinner type = view.findViewById(R.id.spinnerReminderType);
        EditText amount = view.findViewById(R.id.edtReminderAmount);
        Spinner category = view.findViewById(R.id.spinnerReminderCategory);
        EditText due = view.findViewById(R.id.edtReminderDue);
        Spinner repeat = view.findViewById(R.id.spinnerReminderRepeat);
        // After rotation the dialog restores every field itself.
        if (savedInstanceState == null) {
            title.setText(args.getString(ARG_TITLE));
            type.setSelection(Math.max(0, ReminderScreen.TYPES.indexOf(args.getString(ARG_TYPE))));
            if (args.containsKey(ARG_AMOUNT)) {
                amount.setText(String.valueOf(args.getLong(ARG_AMOUNT)));
            }
            String dueDate = args.getString(ARG_DUE);
            due.setText(dueDate != null ? DebtScreen.format(dueDate) : LocalDate.now(DateRanges.ZONE).format(DateRanges.DAY));
            repeat.setSelection(ReminderScreen.REPEATS.indexOf(args.getString(ARG_REPEAT, ReminderEntity.REPEAT_MONTHLY)));
        }
        due.setOnClickListener(v -> {
            LocalDate shown = LocalDate.parse(due.getText(), DateRanges.DAY);
            new DatePickerDialog(requireContext(), (picker, year, month, day) ->
                    due.setText(LocalDate.of(year, month + 1, day).format(DateRanges.DAY)),
                    shown.getYear(), shown.getMonthValue() - 1, shown.getDayOfMonth()).show();
        });

        ArrayAdapter<String> names = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, new ArrayList<>());
        category.setAdapter(names);
        category.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View item, int position, long id) {
                selectedCategoryId = categoryIds.get(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        CategoryRepository.getInstance(requireContext()).observeByType(TransactionType.EXPENSE).observe(this, categories -> {
            String keep = selectedCategoryId;
            categoryIds.clear();
            names.clear();
            for (CategoryEntity expense : categories) {
                categoryIds.add(expense.id);
                names.add(expense.name);
            }
            int index = categoryIds.indexOf(keep);
            if (index >= 0) {
                category.setSelection(index);
            }
            selectedCategoryId = index >= 0 ? keep : categoryIds.isEmpty() ? null : categoryIds.get(0);
        });

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(args.containsKey(ARG_ID) ? R.string.reminder_edit : R.string.reminder_add)
                .setView(view)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        // Set on show instead of in setPositiveButton, so a wrong value keeps the dialog open.
        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            ReminderEntity reminder = new ReminderEntity();
            reminder.id = args.getString(ARG_ID, "");
            reminder.title = title.getText().toString().trim();
            reminder.type = ReminderScreen.TYPES.get(type.getSelectedItemPosition());
            String amountText = amount.getText().toString().trim();
            long expected = MoneyUtils.parseVnd(amountText);
            boolean badAmount = !amountText.isEmpty() && expected <= 0;
            titleLayout.setError(reminder.title.isEmpty() ? getString(R.string.reminder_title_hint) : null);
            amountLayout.setError(badAmount ? getString(R.string.amount_invalid) : null);
            if (reminder.title.isEmpty() || badAmount) {
                return;
            }
            reminder.amount = amountText.isEmpty() ? null : expected;
            reminder.categoryId = selectedCategoryId;
            reminder.dueDate = LocalDate.parse(due.getText(), DateRanges.DAY).toString();
            reminder.repeat = ReminderScreen.REPEATS.get(repeat.getSelectedItemPosition());

            button.setEnabled(false); // one save per tap
            Context app = requireContext().getApplicationContext();
            ReminderRepository.getInstance(app).save(reminder, new RepositoryCallback<ReminderEntity>() {
                @Override
                public void onSuccess(ReminderEntity result) {
                    Toast.makeText(app, R.string.reminder_saved, Toast.LENGTH_SHORT).show();
                    if (isAdded()) {
                        dismiss();
                    }
                }

                @Override
                public void onError(Exception error) {
                    button.setEnabled(true);
                    Toast.makeText(app, error.getMessage(), Toast.LENGTH_LONG).show();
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
