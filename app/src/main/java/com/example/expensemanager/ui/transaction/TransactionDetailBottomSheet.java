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
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.data.local.entity.Transaction;
import com.example.expensemanager.data.local.entity.TransactionWithDetails;
import com.example.expensemanager.util.Constants;
import com.example.expensemanager.util.CurrencyFormatter;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class TransactionDetailBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_TRANSACTION_ID = "arg_transaction_id";

    private TransactionViewModel transactionViewModel;
    private long transactionId = -1L;

    public static TransactionDetailBottomSheet newInstance(long transactionId) {
        TransactionDetailBottomSheet sheet = new TransactionDetailBottomSheet();
        Bundle args = new Bundle();
        args.putLong(ARG_TRANSACTION_ID, transactionId);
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
            transactionId = getArguments().getLong(ARG_TRANSACTION_ID, -1L);
        }
        if (transactionId <= 0) {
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

        transactionViewModel.getTransactionById(transactionId).observe(getViewLifecycleOwner(), details -> {
            if (details == null || details.transaction == null) {
                if (isAdded()) {
                    dismissAllowingStateLoss();
                }
                return;
            }
            bindDetails(details, tvTypeBadge, tvAmount, tvCategory, tvDate, tvNote, tvTagsLabel, chipGroupTags);
        });

        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AddEditTransactionActivity.class);
            intent.putExtra(AddEditTransactionActivity.EXTRA_TRANSACTION_ID, transactionId);
            startActivity(intent);
        });

        btnDelete.setOnClickListener(v -> confirmDelete());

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
        Transaction tx = details.transaction;
        boolean isExpense = Constants.TYPE_EXPENSE.equals(tx.type);

        tvTypeBadge.setText(isExpense ? "Chi tiêu" : "Thu nhập");
        tvTypeBadge.setTextColor(ContextCompat.getColor(
                requireContext(),
                isExpense ? R.color.on_expense_container : R.color.on_income_container));

        String prefix = isExpense ? "-" : "+";
        tvAmount.setText(prefix + CurrencyFormatter.formatVND(tx.amount));
        tvAmount.setTextColor(ContextCompat.getColor(
                requireContext(),
                isExpense ? R.color.expense : R.color.income));

        tvCategory.setText(details.category != null ? details.category.name : "Chưa phân loại");
        tvDate.setText(CurrencyFormatter.formatDate(tx.timestamp));
        tvNote.setText(tx.note != null && !tx.note.trim().isEmpty()
                ? tx.note
                : "Không có ghi chú");

        chipGroupTags.removeAllViews();
        if (details.tags != null && !details.tags.isEmpty()) {
            tvTagsLabel.setVisibility(View.VISIBLE);
            chipGroupTags.setVisibility(View.VISIBLE);
            for (Tag tag : details.tags) {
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

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Xóa giao dịch")
                .setMessage("Bạn có chắc chắn muốn xóa giao dịch này? Dữ liệu sẽ không thể khôi phục.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (dialog, which) ->
                        transactionViewModel.deleteTransaction(transactionId, () -> {
                            if (isAdded()) {
                                requireActivity().runOnUiThread(() -> {
                                    Toast.makeText(requireContext(), "Đã xóa giao dịch", Toast.LENGTH_SHORT).show();
                                    dismissAllowingStateLoss();
                                });
                            }
                        }))
                .show();
    }
}
