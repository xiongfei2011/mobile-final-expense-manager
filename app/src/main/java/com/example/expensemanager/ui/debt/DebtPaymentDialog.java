package com.example.expensemanager.ui.debt;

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
import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.model.DebtPaymentEntity;
import com.example.expensemanager.data.model.DebtProgress;
import com.example.expensemanager.data.repository.DebtRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.DateRanges;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.textfield.TextInputLayout;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Records one payment of a debt, paid today, with the interest suggested from its rate. */
public class DebtPaymentDialog extends DialogFragment {
    static final String TAG = "DebtPaymentDialog";
    private static final String ARG_ID = "id";

    static DebtPaymentDialog newInstance(String debtId) {
        Bundle args = new Bundle();
        args.putString(ARG_ID, debtId);
        DebtPaymentDialog dialog = new DebtPaymentDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        String debtId = requireArguments().getString(ARG_ID);
        Context app = requireContext().getApplicationContext();
        View view = getLayoutInflater().inflate(R.layout.dialog_debt_payment, null);
        TextView info = view.findViewById(R.id.tvDebtPayInfo);
        TextInputLayout principalLayout = view.findViewById(R.id.layoutDebtPrincipal);
        EditText principal = view.findViewById(R.id.edtDebtPrincipal);
        EditText interest = view.findViewById(R.id.edtDebtInterest);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.debt_pay)
                .setView(view)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();

        // The list row may be stale, so the latest numbers are read again.
        DebtRepository.getInstance(app).observeAll().observe(this, debts -> {
            for (DebtProgress progress : debts) {
                if (progress.debt.id.equals(debtId)) {
                    boolean borrowed = DebtEntity.BORROW.equals(progress.debt.type);
                    dialog.setTitle(borrowed ? R.string.debt_pay : R.string.debt_collect);
                    info.setText(getString(R.string.debt_pay_info, CurrencyFormatter.formatVND(progress.remaining()),
                            BigDecimal.valueOf(progress.debt.interestRate).stripTrailingZeros().toPlainString()));
                    // Filled once; after rotation or a later update the typed values stay.
                    if (savedInstanceState == null && principal.getText().length() == 0
                            && interest.getText().length() == 0) {
                        principal.setText(String.valueOf(progress.remaining()));
                        interest.setText(String.valueOf(progress.suggestedInterest(LocalDate.now(DateRanges.ZONE))));
                    }
                }
            }
        });

        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            long principalAmount = MoneyUtils.parseVnd(principal.getText().toString());
            long interestAmount = MoneyUtils.parseVnd(interest.getText().toString());
            button.setEnabled(false); // one save per tap
            DebtRepository.getInstance(app).pay(debtId, principalAmount, interestAmount, System.currentTimeMillis(),
                    new RepositoryCallback<DebtPaymentEntity>() {
                        @Override
                        public void onSuccess(DebtPaymentEntity result) {
                            Toast.makeText(app, R.string.debt_paid, Toast.LENGTH_SHORT).show();
                            if (isAdded()) {
                                dismiss();
                            }
                        }

                        @Override
                        public void onError(Exception error) {
                            if (isAdded()) {
                                button.setEnabled(true);
                                principalLayout.setError(error.getMessage());
                            } else {
                                Toast.makeText(app, error.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        }
                    });
        }));
        return dialog;
    }
}
