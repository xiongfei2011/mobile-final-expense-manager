package com.example.expensemanager.ui.category;

import com.example.expensemanager.util.CurrencyFormatter;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.expensemanager.R;
import com.example.expensemanager.data.local.entity.Category;
import com.example.expensemanager.data.repository.CategoryRepository;
import com.example.expensemanager.util.Constants;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import java.util.ArrayList;
import java.util.List;


public class CategoryActivity extends AppCompatActivity {

    private CategoryViewModel viewModel;
    private CategoryAdapter adapter;
    private List<Category> currentCategoryList = new ArrayList<>();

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
            public void onRenameClick(Category category) {
                showRenameDialog(category);
            }

            @Override
            public void onDeleteClick(Category category) {
                handleDeleteCategory(category);
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    viewModel.setCategoryType(Constants.TYPE_EXPENSE);
                } else {
                    viewModel.setCategoryType(Constants.TYPE_INCOME);
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        viewModel.getCategories().observe(this, categories -> {
            currentCategoryList = categories;
            adapter.submitList(categories);
        });

        viewModel.getToastMessage().observe(this, msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            }
        });

        fabAdd.setOnClickListener(v -> showAddDialog());
    }

    private void showAddDialog() {
        EditText input = new EditText(this);
        input.setHint("Nhập tên danh mục mới");

        new AlertDialog.Builder(this)
                .setTitle("Thêm danh mục")
                .setView(input)
                .setPositiveButton("Lưu", (dialog, which) -> viewModel.addCategory(input.getText().toString()))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showRenameDialog(Category category) {
        EditText input = new EditText(this);
        input.setText(category.name);

        new AlertDialog.Builder(this)
                .setTitle("Đổi tên danh mục")
                .setView(input)
                .setPositiveButton("Cập nhật", (dialog, which) -> viewModel.renameCategory(category, input.getText().toString()))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void handleDeleteCategory(Category category) {
        viewModel.checkDeleteCategory(category, new CategoryRepository.DeleteCheckCallback() {
            @Override
            public void onCanDeleteDirectly() {
                runOnUiThread(() -> new AlertDialog.Builder(CategoryActivity.this)
                        .setTitle("Xác nhận xóa")
                        .setMessage("Bạn có chắc muốn xóa danh mục '" + category.name + "'?")
                        .setPositiveButton("Xóa", (d, w) -> viewModel.deleteDirectly(category))
                        .setNegativeButton("Hủy", null)
                        .show());
            }

            @Override
            public void onRequireMigration(int transactionCount) {
                runOnUiThread(() -> showMigrationDialog(category, transactionCount));
            }
        });
    }

    private void showMigrationDialog(Category oldCategory, int transactionCount) {
        List<Category> alternatives = new ArrayList<>();
        List<String> alternativeNames = new ArrayList<>();
        for (Category c : currentCategoryList) {
            if (c.id != oldCategory.id) {
                alternatives.add(c);
                alternativeNames.add(c.name);
            }
        }

        if (alternatives.isEmpty()) {
            Toast.makeText(this, "Không có danh mục thay thế cùng loại để chuyển giao dịch!", Toast.LENGTH_LONG).show();
            return;
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(48, 24, 48, 16);

        TextView tvInfo = new TextView(this);
        tvInfo.setText("Danh mục '" + oldCategory.name + "' đang chứa " + transactionCount +
                " giao dịch. Vui lòng chọn danh mục thay thế trước khi xóa:");
        container.addView(tvInfo);

        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, alternativeNames);
        spinner.setAdapter(spinnerAdapter);
        container.addView(spinner);

        new AlertDialog.Builder(this)
                .setTitle("Chuyển đổi giao dịch")
                .setView(container)
                .setPositiveButton("Chuyển & Xóa", (dialog, which) -> {
                    Category target = alternatives.get(spinner.getSelectedItemPosition());
                    viewModel.migrateAndDelete(oldCategory, target.id);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}