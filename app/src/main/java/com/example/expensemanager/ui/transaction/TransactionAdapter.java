package com.example.expensemanager.ui.transaction;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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

import java.util.List;
import java.util.Objects;

public class TransactionAdapter extends ListAdapter<TransactionWithDetails, TransactionAdapter.TransactionViewHolder> {

    public interface OnTagDetachListener {
        void onDetachTag(long transactionId, long tagId);
    }

    public interface OnTransactionClickListener {
        void onTransactionClick(TransactionWithDetails item);
    }

    private final OnTagDetachListener tagDetachListener;
    @Nullable
    private final OnTransactionClickListener transactionClickListener;

    public TransactionAdapter(OnTagDetachListener tagDetachListener) {
        this(tagDetachListener, null);
    }

    public TransactionAdapter(
            OnTagDetachListener tagDetachListener,
            @Nullable OnTransactionClickListener transactionClickListener) {
        super(DIFF_CALLBACK);
        this.tagDetachListener = tagDetachListener;
        this.transactionClickListener = transactionClickListener;
    }

    private static final DiffUtil.ItemCallback<TransactionWithDetails> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<TransactionWithDetails>() {
                @Override
                public boolean areItemsTheSame(@NonNull TransactionWithDetails oldItem, @NonNull TransactionWithDetails newItem) {
                    return oldItem.transaction.id == newItem.transaction.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull TransactionWithDetails oldItem, @NonNull TransactionWithDetails newItem) {
                    if (Double.compare(oldItem.transaction.amount, newItem.transaction.amount) != 0) {
                        return false;
                    }
                    if (oldItem.transaction.timestamp != newItem.transaction.timestamp) {
                        return false;
                    }
                    if (!Objects.equals(oldItem.transaction.type, newItem.transaction.type)) {
                        return false;
                    }
                    if (!Objects.equals(oldItem.transaction.note, newItem.transaction.note)) {
                        return false;
                    }
                    Long oldCatId = oldItem.category != null ? oldItem.category.id : null;
                    Long newCatId = newItem.category != null ? newItem.category.id : null;
                    String oldCatName = oldItem.category != null ? oldItem.category.name : null;
                    String newCatName = newItem.category != null ? newItem.category.name : null;
                    if (!Objects.equals(oldCatId, newCatId) || !Objects.equals(oldCatName, newCatName)) {
                        return false;
                    }
                    return areTagsEqual(oldItem.tags, newItem.tags);
                }

                private boolean areTagsEqual(@Nullable List<Tag> oldTags, @Nullable List<Tag> newTags) {
                    int oldSize = oldTags == null ? 0 : oldTags.size();
                    int newSize = newTags == null ? 0 : newTags.size();
                    if (oldSize != newSize) {
                        return false;
                    }
                    for (int i = 0; i < oldSize; i++) {
                        Tag oldTag = oldTags.get(i);
                        Tag newTag = newTags.get(i);
                        if (oldTag.id != newTag.id || !Objects.equals(oldTag.name, newTag.name)) {
                            return false;
                        }
                    }
                    return true;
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
        holder.bind(getItem(position), tagDetachListener, transactionClickListener);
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

        public void bind(
                TransactionWithDetails item,
                OnTagDetachListener tagListener,
                @Nullable OnTransactionClickListener clickListener) {
            tvCategoryName.setText(item.category != null ? item.category.name : "Chưa phân loại");
            String note = item.transaction.note;
            tvNote.setText(note != null && !note.trim().isEmpty() ? note : "Không có ghi chú");
            tvDate.setText(CurrencyFormatter.formatDate(item.transaction.timestamp));

            boolean isExpense = Constants.TYPE_EXPENSE.equals(item.transaction.type);
            String prefix = isExpense ? "-" : "+";
            tvAmount.setText(prefix + CurrencyFormatter.formatVND(item.transaction.amount));
            int colorRes = isExpense ? R.color.expense : R.color.income;
            tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), colorRes));

            chipGroupTags.removeAllViews();
            if (item.tags != null && !item.tags.isEmpty()) {
                chipGroupTags.setVisibility(View.VISIBLE);
                for (Tag tag : item.tags) {
                    Chip chip = new Chip(itemView.getContext());
                    chip.setText("#" + tag.name);
                    chip.setCloseIconVisible(true);
                    chip.setOnCloseIconClickListener(v -> {
                        if (tagListener != null) {
                            tagListener.onDetachTag(item.transaction.id, tag.id);
                        }
                    });
                    chipGroupTags.addView(chip);
                }
            } else {
                chipGroupTags.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onTransactionClick(item);
                }
            });
        }
    }
}
