package com.example.expensemanager.ui.debt;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.repository.DebtRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.util.DateRanges;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.textfield.TextInputLayout;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Adds or edits one debt. A DialogFragment, so what was typed survives rotation. */
public class DebtEditDialog extends DialogFragment {
    static final String TAG = "DebtEditDialog";
    private static final String ARG_ID = "id";
    private static final String ARG_TYPE = "type";
    private static final String ARG_PERSON = "person";
    private static final String ARG_AMOUNT = "amount";
    private static final String ARG_RATE = "rate";
    private static final String ARG_START = "start";
    private static final String ARG_DUE = "due";
    private static final String ARG_NOTE = "note";

    static DebtEditDialog newInstance(@Nullable DebtEntity existing) {
        Bundle args = new Bundle();
        if (existing != null) {
            args.putString(ARG_ID, existing.id);
            args.putString(ARG_TYPE, existing.type);
            args.putString(ARG_PERSON, existing.personName);
            args.putLong(ARG_AMOUNT, existing.amount);
            args.putDouble(ARG_RATE, existing.interestRate);
            args.putString(ARG_START, existing.startDate);
            args.putString(ARG_DUE, existing.dueDate);
            args.putString(ARG_NOTE, existing.note);
        }
        DebtEditDialog dialog = new DebtEditDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle args = requireArguments();
        View view = getLayoutInflater().inflate(R.layout.dialog_debt, null);
        RadioGroup type = view.findViewById(R.id.debt_type);
        TextInputLayout personLayout = view.findViewById(R.id.layoutDebtPerson);
        TextInputLayout amountLayout = view.findViewById(R.id.layoutDebtAmount);
        TextInputLayout rateLayout = view.findViewById(R.id.layoutDebtRate);
        EditText person = view.findViewById(R.id.edtDebtPerson);
        EditText amount = view.findViewById(R.id.edtDebtAmount);
        EditText rate = view.findViewById(R.id.edtDebtRate);
        EditText start = view.findViewById(R.id.edtDebtStart);
        EditText due = view.findViewById(R.id.edtDebtDue);
        EditText note = view.findViewById(R.id.edtDebtNote);
        // After rotation the dialog restores every field itself.
        if (savedInstanceState == null) {
            type.check(DebtEntity.LEND.equals(args.getString(ARG_TYPE)) ? R.id.debt_type_lend : R.id.debt_type_borrow);
            person.setText(args.getString(ARG_PERSON));
            if (args.containsKey(ARG_AMOUNT)) {
                amount.setText(String.valueOf(args.getLong(ARG_AMOUNT)));
            }
            double savedRate = args.getDouble(ARG_RATE);
            if (savedRate > 0) {
                rate.setText(BigDecimal.valueOf(savedRate).stripTrailingZeros().toPlainString());
            }
            String startDate = args.getString(ARG_START);
            start.setText(startDate != null ? DebtScreen.format(startDate)
                    : LocalDate.now(DateRanges.ZONE).format(DebtScreen.DAY));
            String dueDate = args.getString(ARG_DUE);
            due.setText(dueDate != null ? DebtScreen.format(dueDate) : null);
            note.setText(args.getString(ARG_NOTE));
        }
        start.setOnClickListener(v -> pickDate(start, false));
        due.setOnClickListener(v -> pickDate(due, true));

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(args.containsKey(ARG_ID) ? R.string.debt_edit : R.string.debt_add)
                .setView(view)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        // Set on show instead of in setPositiveButton, so a wrong value keeps the dialog open.
        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            DebtEntity debt = new DebtEntity();
            debt.id = args.getString(ARG_ID, "");
            debt.type = type.getCheckedRadioButtonId() == R.id.debt_type_lend ? DebtEntity.LEND : DebtEntity.BORROW;
            debt.personName = person.getText().toString().trim();
            debt.amount = MoneyUtils.parseVnd(amount.getText().toString());
            Double parsedRate = parseRate(rate.getText().toString());
            personLayout.setError(debt.personName.isEmpty() ? getString(R.string.debt_person_hint) : null);
            amountLayout.setError(debt.amount <= 0 ? getString(R.string.budget_limit_invalid) : null);
            rateLayout.setError(parsedRate == null ? getString(R.string.debt_rate_hint) : null);
            if (debt.personName.isEmpty() || debt.amount <= 0 || parsedRate == null) {
                return;
            }
            debt.interestRate = parsedRate;
            debt.startDate = LocalDate.parse(start.getText(), DebtScreen.DAY).toString();
            debt.dueDate = TextUtils.isEmpty(due.getText()) ? null : LocalDate.parse(due.getText(), DebtScreen.DAY).toString();
            String noteText = note.getText().toString().trim();
            debt.note = noteText.isEmpty() ? null : noteText;

            button.setEnabled(false); // one save per tap
            Context app = requireContext().getApplicationContext();
            DebtRepository.getInstance(app).save(debt, new RepositoryCallback<DebtEntity>() {
                @Override
                public void onSuccess(DebtEntity result) {
                    Toast.makeText(app, R.string.debt_saved, Toast.LENGTH_SHORT).show();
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

    /** Empty means no interest; null means not a number from 0 to 100. */
    @Nullable
    private static Double parseRate(String text) {
        String value = text.trim().replace(',', '.');
        if (value.isEmpty()) {
            return 0.0;
        }
        try {
            double rate = Double.parseDouble(value);
            return rate >= 0 && rate <= 100 ? rate : null;
        } catch (NumberFormatException notANumber) {
            return null;
        }
    }

    private void pickDate(EditText field, boolean optional) {
        LocalDate shown = TextUtils.isEmpty(field.getText())
                ? LocalDate.now(DateRanges.ZONE) : LocalDate.parse(field.getText(), DebtScreen.DAY);
        DatePickerDialog picker = new DatePickerDialog(requireContext(), (view, year, month, day) ->
                field.setText(LocalDate.of(year, month + 1, day).format(DebtScreen.DAY)),
                shown.getYear(), shown.getMonthValue() - 1, shown.getDayOfMonth());
        if (optional) {
            picker.setButton(DatePickerDialog.BUTTON_NEUTRAL, getString(R.string.debt_no_due),
                    (dialog, which) -> field.setText(null));
        }
        picker.show();
    }
}
