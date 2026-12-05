package com.example.expensemanager.ui.category;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.expensemanager.R;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.ui.common.FormDialog;
import com.example.expensemanager.ui.common.SafeArea;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class CategoryActivity extends AppCompatActivity {
    private CategoryViewModel viewModel;
    private CategoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SafeArea.setContentView(this, R.layout.activity_category, R.id.categoryRoot);
        MaterialToolbar toolbar = findViewById(R.id.toolbarCategory);
        toolbar.setNavigationOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(CategoryViewModel.class);

        TabLayout tabLayout = findViewById(R.id.tabLayoutCategoryType);
        RecyclerView recyclerView = findViewById(R.id.rvCategories);
        FloatingActionButton fabAdd = findViewById(R.id.fabAddCategory);

        adapter = new CategoryAdapter(new CategoryAdapter.OnCategoryActionListener() {
            @Override
            public void onRenameClick(CategoryEntity category) {
                showRenameDialog(category);
            }

            @Override
            public void onDeleteClick(CategoryEntity category) {
                confirmDelete(category);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    viewModel.setCategoryType(TransactionType.EXPENSE);
                } else {
                    viewModel.setCategoryType(TransactionType.INCOME);
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        viewModel.getCategories().observe(this, adapter::submitList);

        viewModel.getToastMessage().observe(this, msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            }
        });

        fabAdd.setOnClickListener(v -> showAddDialog());
    }

    private void showAddDialog() {
        FormDialog.show(this, R.string.category_add_title, R.string.category_name_hint,
                R.string.category_name_required, null, 0, 0, false, null,
                form -> viewModel.addCategory(form.name));
    }

    private void showRenameDialog(CategoryEntity category) {
        FormDialog.show(this, R.string.category_rename_title, R.string.category_name_hint,
                R.string.category_name_required, category.name, 0, 0, false, null,
                form -> viewModel.renameCategory(category, form.name));
    }

    private void confirmDelete(CategoryEntity category) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.category_delete_title)
                .setMessage(getString(R.string.category_delete_message, category.name))
                .setPositiveButton(R.string.action_delete, (d, w) -> viewModel.deleteCategory(category))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
