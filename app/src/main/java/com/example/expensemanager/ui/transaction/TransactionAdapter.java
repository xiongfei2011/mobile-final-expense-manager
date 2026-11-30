package com.example.expensemanager.ui.transaction;


import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.example.expensemanager.R;
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.data.local.entity.TransactionWithDetails;
import com.example.expensemanager.util.Constants;
import com.example.expensemanager.util.CurrencyFormatter;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

public class TransactionAdapter extends ListAdapter<TransactionWithDetails, TransactionAdapter.TransactionViewHolder> {

    public interface OnTagDetachListener {
        void onDetachTag(long transactionId, long tagId);
    }

    private final OnTagDetachListener tagDetachListener;

    public TransactionAdapter(OnTagDetachListener tagDetachListener) {
        super(DIFF_CALLBACK);
        this.tagDetachListener = tagDetachListener;
    }

    private static final DiffUtil.ItemCallback<TransactionWithDetails> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<TransactionWithDetails>() {
                @Override
                public boolean areItemsTheSame(@NonNull TransactionWithDetails oldItem, @NonNull TransactionWithDetails newItem) {
                    return oldItem.transaction.id == newItem.transaction.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull TransactionWithDetails oldItem, @NonNull TransactionWithDetails newItem) {
                    return oldItem.transaction.amount == newItem.transaction.amount
                            && oldItem.tags.size() == newItem.tags.size()
                            && oldItem.category.id == newItem.category.id;
                }
            };

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        holder.bind(getItem(position), tagDetachListener);
    }

    static class TransactionViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvCategoryName;
        private final TextView tvNote;
        private final TextView tvAmount;
        private final TextView tvDate;
        private final ChipGroup chipGroupTags;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategoryName = itemView.findViewById(R.id.tvTxCategory);
            tvNote = itemView.findViewById(R.id.tvTxNote);
            tvAmount = itemView.findViewById(R.id.tvTxAmount);
            tvDate = itemView.findViewById(R.id.tvTxDate);
            chipGroupTags = itemView.findViewById(R.id.chipGroupTxTags);
        }

        public void bind(TransactionWithDetails item, OnTagDetachListener listener) {
            tvCategoryName.setText(item.category != null ? item.category.name : "Chưa phân loại");
            tvNote.setText(item.transaction.note != null && !item.transaction.note.isEmpty()
                    ? item.transaction.note : "Không có ghi chú");
            tvDate.setText(CurrencyFormatter.formatDate(item.transaction.timestamp));

            boolean isExpense = Constants.TYPE_EXPENSE.equals(item.transaction.type);
            String prefix = isExpense ? "-" : "+";
            tvAmount.setText(prefix + CurrencyFormatter.formatVND(item.transaction.amount));
            int colorRes = isExpense ? android.R.color.holo_red_dark : android.R.color.holo_green_dark;
            tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), colorRes));

            chipGroupTags.removeAllViews();
            if (item.tags != null) {
                for (Tag tag : item.tags) {
                    Chip chip = new Chip(itemView.getContext());
                    chip.setText("#" + tag.name);
                    chip.setCloseIconVisible(true);
                    chip.setOnCloseIconClickListener(v -> {
                        if (listener != null) {
                            listener.onDetachTag(item.transaction.id, tag.id);
                        }
                    });
                    chipGroupTags.addView(chip);
                }
            }
        }
    }
}