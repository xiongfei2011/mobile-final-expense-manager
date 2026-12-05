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
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionWithDetails;
import com.example.expensemanager.data.model.TransactionType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

public class TransactionAdapter extends ListAdapter<TransactionWithDetails, TransactionAdapter.TransactionViewHolder> {

    public interface OnTagDetachListener {
        void onDetachTag(String transactionId, String tagId);
    }

    public interface OnItemClickListener {
        void onItemClick(TransactionWithDetails item);
    }

    private final OnTagDetachListener tagDetachListener;
    private final OnItemClickListener itemClickListener;

    public TransactionAdapter(OnTagDetachListener tagDetachListener, OnItemClickListener itemClickListener) {
        super(DIFF_CALLBACK);
        this.tagDetachListener = tagDetachListener;
        this.itemClickListener = itemClickListener;
    }

    private static final DiffUtil.ItemCallback<TransactionWithDetails> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<TransactionWithDetails>() {
                @Override
                public boolean areItemsTheSame(@NonNull TransactionWithDetails oldItem, @NonNull TransactionWithDetails newItem) {
                    return oldItem.transaction.id.equals(newItem.transaction.id);
                }

                @Override
                public boolean areContentsTheSame(@NonNull TransactionWithDetails oldItem, @NonNull TransactionWithDetails newItem) {
                    // Everything the row shows: an edit bumps updatedAt; renames change the names.
                    return oldItem.transaction.updatedAt == newItem.transaction.updatedAt
                            && Objects.equals(categoryName(oldItem), categoryName(newItem))
                            && shownTags(oldItem).equals(shownTags(newItem));
                }
            };

    private static String categoryName(TransactionWithDetails item) {
        return item.category != null ? item.category.name : null;
    }

    private static List<String> shownTags(TransactionWithDetails item) {
        List<String> shown = new ArrayList<>();
        for (TagEntity tag : item.tags) {
            shown.add(tag.id + "#" + tag.name);
        }
        return shown;
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        TransactionWithDetails item = getItem(position);
        holder.bind(item, tagDetachListener);
        holder.itemView.setOnClickListener(v -> itemClickListener.onItemClick(item));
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
            tvCategoryName.setText(item.category != null ? item.category.name
                    : itemView.getContext().getString(R.string.tx_no_category));
            tvNote.setText(item.transaction.note != null && !item.transaction.note.isEmpty()
                    ? item.transaction.note : itemView.getContext().getString(R.string.tx_no_note));
            String date = CurrencyFormatter.formatDate(item.transaction.date);
            // Only listed while "show hidden" is on: mark them so they are not mistaken for visible ones.
            tvDate.setText(item.transaction.isHidden
                    ? itemView.getContext().getString(R.string.tx_hidden_mark, date) : date);

            boolean isExpense = TransactionType.EXPENSE.equals(item.transaction.type);
            String prefix = isExpense ? "-" : "+";
            String formatted = CurrencyFormatter.formatOriginal(
                    item.transaction.amount, item.transaction.currency);
            if (!MoneyUtils.VND.equals(item.transaction.currency)) {
                formatted += " (" + CurrencyFormatter.formatVND(item.transaction.amountVnd) + ")";
            }
            tvAmount.setText(prefix + formatted);
            int colorRes = isExpense ? R.color.expense : R.color.income;
            tvAmount.setTextColor(ContextCompat.getColor(itemView.getContext(), colorRes));

            chipGroupTags.removeAllViews();
            if (item.tags != null) {
                for (TagEntity tag : item.tags) {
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