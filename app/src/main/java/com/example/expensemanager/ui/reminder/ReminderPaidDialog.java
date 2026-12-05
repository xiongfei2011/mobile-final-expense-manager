package com.example.expensemanager.ui.reminder;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.ReminderWithCategory;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.repository.ReminderRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.budget.BudgetNotifier;
import com.example.expensemanager.ui.transaction.UnusualExpense;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.textfield.TextInputLayout;

/** "Đã thanh toán": asks the amount actually paid, prefilled with the expected one, and records it today. */
public class ReminderPaidDialog extends DialogFragment {
    static final String TAG = "ReminderPaidDialog";
    private static final String ARG_ID = "id";
    private static final String ARG_TITLE = "title";
    private static final String ARG_CATEGORY = "category";
    private static final String ARG_AMOUNT = "amount";

    static ReminderPaidDialog newInstance(ReminderWithCategory item) {
        Bundle args = new Bundle();
        args.putString(ARG_ID, item.reminder.id);
        args.putString(ARG_TITLE, item.reminder.title);
        args.putString(ARG_CATEGORY, item.categoryName);
        if (item.reminder.amount != null) {
            args.putLong(ARG_AMOUNT, item.reminder.amount);
        }
        ReminderPaidDialog dialog = new ReminderPaidDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle args = requireArguments();
        View view = getLayoutInflater().inflate(R.layout.dialog_reminder_paid, null);
        String category = args.getString(ARG_CATEGORY);
        ((TextView) view.findViewById(R.id.tvReminderPaidInfo)).setText(getString(R.string.reminder_paid_message,
                args.getString(ARG_TITLE), category != null ? category : getString(R.string.reminder_category_other)));
        TextInputLayout amountLayout = view.findViewById(R.id.layoutReminderPaidAmount);
        EditText amount = view.findViewById(R.id.edtReminderPaidAmount);
        if (savedInstanceState == null && args.containsKey(ARG_AMOUNT)) {
            amount.setText(String.valueOf(args.getLong(ARG_AMOUNT)));
        }

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.reminder_mark_paid)
                .setView(view)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            long paid = MoneyUtils.parseVnd(amount.getText().toString());
            if (paid <= 0) {
                amountLayout.setError(getString(R.string.amount_invalid));
                return;
            }
            button.setEnabled(false); // one save per tap
            Context app = requireContext().getApplicationContext();
            ReminderRepository.getInstance(app).markPaid(args.getString(ARG_ID), paid, System.currentTimeMillis(),
                    new RepositoryCallback<TransactionEntity>() {
                        @Override
                        public void onSuccess(TransactionEntity saved) {
                            Toast.makeText(app, R.string.reminder_paid, Toast.LENGTH_SHORT).show();
                            // It is a real expense, so it may push a budget past 80% or 100%.
                            BudgetNotifier.checkAfterSave(app, saved);
                            UnusualExpense.checkAfterSave(app, saved);
                            if (isAdded()) {
                                dismiss();
                            }
                        }

                        @Override
                        public void onError(Exception error) {
                            if (isAdded()) {
                                button.setEnabled(true);
                                amountLayout.setError(error.getMessage());
                            } else {
                                Toast.makeText(app, error.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        }
                    });
        }));
        return dialog;
    }
}
