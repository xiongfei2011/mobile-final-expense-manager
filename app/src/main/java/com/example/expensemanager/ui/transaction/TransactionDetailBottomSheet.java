package com.example.expensemanager.ui.transaction;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.model.TransactionWithDetails;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class TransactionDetailBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_TRANSACTION_ID = "arg_transaction_id";

    private TransactionViewModel transactionViewModel;
    @Nullable
    private String transactionId;
    private boolean hidden;

    public static TransactionDetailBottomSheet newInstance(String transactionId) {
        TransactionDetailBottomSheet sheet = new TransactionDetailBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_TRANSACTION_ID, transactionId);
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_transaction_detail, container, false);

        if (getArguments() != null) {
            transactionId = getArguments().getString(ARG_TRANSACTION_ID);
        }
        if (transactionId == null) {
            dismiss();
            return view;
        }

        transactionViewModel = new ViewModelProvider(requireActivity()).get(TransactionViewModel.class);

        TextView tvTypeBadge = view.findViewById(R.id.tvDetailTypeBadge);
        TextView tvAmount = view.findViewById(R.id.tvDetailAmount);
        TextView tvCategory = view.findViewById(R.id.tvDetailCategory);
        TextView tvDate = view.findViewById(R.id.tvDetailDate);
        TextView tvNote = view.findViewById(R.id.tvDetailNote);
        TextView tvTagsLabel = view.findViewById(R.id.tvDetailTagsLabel);
        ChipGroup chipGroupTags = view.findViewById(R.id.chipGroupDetailTags);
        MaterialButton btnEdit = view.findViewById(R.id.btnDetailEdit);
        MaterialButton btnDelete = view.findViewById(R.id.btnDetailDelete);
        MaterialButton btnHide = view.findViewById(R.id.btnDetailHide);

        transactionViewModel.getTransaction(transactionId).observe(getViewLifecycleOwner(), details -> {
            if (details == null || details.transaction == null) {
                if (isAdded()) {
                    dismissAllowingStateLoss();
                }
                return;
            }
            bindDetails(details, tvTypeBadge, tvAmount, tvCategory, tvDate, tvNote, tvTagsLabel, chipGroupTags);
            hidden = details.transaction.isHidden;
            btnHide.setText(hidden ? R.string.tx_unhide : R.string.tx_hide);
        });

        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AddEditTransactionActivity.class);
            intent.putExtra(AddEditTransactionActivity.EXTRA_TRANSACTION_ID, transactionId);
            startActivity(intent);
        });

        btnDelete.setOnClickListener(v -> confirmDelete());
        btnHide.setOnClickListener(v -> toggleHidden());

        return view;
    }

    private void bindDetails(
            @NonNull TransactionWithDetails details,
            TextView tvTypeBadge,
            TextView tvAmount,
            TextView tvCategory,
            TextView tvDate,
            TextView tvNote,
            TextView tvTagsLabel,
            ChipGroup chipGroupTags) {
        TransactionEntity tx = details.transaction;
        boolean isExpense = TransactionType.EXPENSE.equals(tx.type);

        tvTypeBadge.setText(isExpense ? R.string.tx_type_expense : R.string.tx_type_income);
        tvTypeBadge.setTextColor(ContextCompat.getColor(
                requireContext(),
                isExpense ? R.color.on_expense_container : R.color.on_income_container));

        String prefix = isExpense ? "-" : "+";
        String amount = CurrencyFormatter.formatOriginal(tx.amount, tx.currency);
        if (!MoneyUtils.VND.equals(tx.currency)) {
            amount += " (" + CurrencyFormatter.formatVND(tx.amountVnd) + ")";
        }
        tvAmount.setText(prefix + amount);
        tvAmount.setTextColor(ContextCompat.getColor(
                requireContext(),
                isExpense ? R.color.expense : R.color.income));

        tvCategory.setText(details.category != null ? details.category.name : getString(R.string.tx_no_category));
        tvDate.setText(CurrencyFormatter.formatDate(tx.date));
        tvNote.setText(tx.note != null && !tx.note.trim().isEmpty()
                ? tx.note
                : getString(R.string.tx_no_note));

        chipGroupTags.removeAllViews();
        if (details.tags != null && !details.tags.isEmpty()) {
            tvTagsLabel.setVisibility(View.VISIBLE);
            chipGroupTags.setVisibility(View.VISIBLE);
            for (TagEntity tag : details.tags) {
                Chip chip = new Chip(requireContext());
                chip.setText("#" + tag.name);
                chip.setClickable(false);
                chipGroupTags.addView(chip);
            }
        } else {
            tvTagsLabel.setVisibility(View.GONE);
            chipGroupTags.setVisibility(View.GONE);
        }
    }

    /** Hiding closes the sheet unless hidden transactions are shown: the transaction leaves the list. */
    private void toggleHidden() {
        boolean hide = !hidden;
        android.content.Context app = requireContext().getApplicationContext();
        transactionViewModel.setHidden(transactionId, hide, new RepositoryCallback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Toast.makeText(app, hide ? R.string.tx_hidden_done : R.string.tx_unhidden_done,
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(app, error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tx_delete_title)
                .setMessage(R.string.tx_delete_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    // The sheet may be gone when the callback runs.
                    android.content.Context app = requireContext().getApplicationContext();
                    transactionViewModel.deleteTransaction(transactionId, new RepositoryCallback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                Toast.makeText(app, R.string.tx_deleted, Toast.LENGTH_SHORT).show();
                                if (isAdded()) {
                                    dismissAllowingStateLoss();
                                }
                            }

                            @Override
                            public void onError(Exception error) {
                                Toast.makeText(app, error.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
                })
                .show();
    }
}
