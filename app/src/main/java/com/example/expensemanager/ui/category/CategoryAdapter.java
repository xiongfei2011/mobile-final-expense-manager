package com.example.expensemanager.ui.category;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.example.expensemanager.R;
import com.example.expensemanager.data.model.CategoryEntity;
import com.google.android.material.chip.Chip;

public class CategoryAdapter extends ListAdapter<CategoryEntity, CategoryAdapter.CategoryViewHolder> {
    public interface OnCategoryActionListener {
        void onRenameClick(CategoryEntity category);
        void onDeleteClick(CategoryEntity category);
    }

    private final OnCategoryActionListener listener;

    public CategoryAdapter(OnCategoryActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<CategoryEntity> DIFF_CALLBACK = new DiffUtil.ItemCallback<CategoryEntity>() {
        @Override
        public boolean areItemsTheSame(@NonNull CategoryEntity oldItem, @NonNull CategoryEntity newItem) {
            return oldItem.id.equals(newItem.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull CategoryEntity oldItem, @NonNull CategoryEntity newItem) {
            return oldItem.name.equals(newItem.name)
                    && oldItem.type.equals(newItem.type)
                    && oldItem.isDefault() == newItem.isDefault();
        }
    };

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvName;
        private final Chip chipDefault;
        private final ImageButton btnEdit;
        private final ImageButton btnDelete;

        public CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvCategoryName);
            chipDefault = itemView.findViewById(R.id.chipDefaultBadge);
            btnEdit = itemView.findViewById(R.id.btnEditCategory);
            btnDelete = itemView.findViewById(R.id.btnDeleteCategory);
        }

        public void bind(CategoryEntity category, OnCategoryActionListener listener) {
            tvName.setText(category.name);
            chipDefault.setVisibility(category.isDefault() ? View.VISIBLE : View.GONE);
            btnEdit.setVisibility(category.isDefault() ? View.GONE : View.VISIBLE);
            btnDelete.setVisibility(category.isDefault() ? View.GONE : View.VISIBLE);

            btnEdit.setOnClickListener(v -> listener.onRenameClick(category));
            btnDelete.setOnClickListener(v -> listener.onDeleteClick(category));
        }
    }
}
