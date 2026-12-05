package com.example.expensemanager.ui.category;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.expensemanager.R;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;


public class CategoryActivity extends AppCompatActivity {

    private CategoryViewModel viewModel;
    private CategoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category);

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
        EditText input = new EditText(this);
        input.setHint(R.string.category_name_hint);

        new AlertDialog.Builder(this)
                .setTitle(R.string.category_add_title)
                .setView(input)
                .setPositiveButton(R.string.action_save, (dialog, which) -> viewModel.addCategory(input.getText().toString()))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void showRenameDialog(CategoryEntity category) {
        EditText input = new EditText(this);
        input.setText(category.name);

        new AlertDialog.Builder(this)
                .setTitle(R.string.category_rename_title)
                .setView(input)
                .setPositiveButton(R.string.action_update, (dialog, which) -> viewModel.renameCategory(category, input.getText().toString()))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void confirmDelete(CategoryEntity category) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.category_delete_title)
                .setMessage(getString(R.string.category_delete_message, category.name))
                .setPositiveButton(R.string.action_delete, (d, w) -> viewModel.deleteCategory(category))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
