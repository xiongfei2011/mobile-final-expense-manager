package com.example.expensemanager.ui.transaction;

import com.example.expensemanager.util.CurrencyFormatter;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.example.expensemanager.R;
import com.example.expensemanager.data.local.entity.Category;
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.ui.category.CategoryViewModel;
import com.example.expensemanager.ui.tag.TagManagementBottomSheet;
import com.example.expensemanager.util.Constants;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.ArrayList;
import java.util.List;
public class AddEditTransactionActivity extends AppCompatActivity {

    private TransactionViewModel transactionViewModel;
    private CategoryViewModel categoryViewModel;

    private List<Category> categoryList = new ArrayList<>();
    private final List<Tag> selectedTags = new ArrayList<>();
    private String selectedType = Constants.TYPE_EXPENSE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        transactionViewModel = new ViewModelProvider(this).get(TransactionViewModel.class);
        categoryViewModel = new ViewModelProvider(this).get(CategoryViewModel.class);

        MaterialButtonToggleGroup toggleType = findViewById(R.id.toggleTransactionType);
        EditText edtAmount = findViewById(R.id.edtAmount);
        EditText edtNote = findViewById(R.id.edtNote);
        Spinner spinnerCategory = findViewById(R.id.spinnerCategory);
        Button btnSelectTags = findViewById(R.id.btnSelectTags);
        ChipGroup chipGroupSelectedTags = findViewById(R.id.chipGroupSelectedTags);
        Button btnSave = findViewById(R.id.btnSaveTransaction);

        toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnTypeExpense) {
                selectedType = Constants.TYPE_EXPENSE;
            } else {
                selectedType = Constants.TYPE_INCOME;
            }
            categoryViewModel.setCategoryType(selectedType);
        });

        categoryViewModel.getCategories().observe(this, categories -> {
            categoryList = categories;
            List<String> names = new ArrayList<>();
            for (Category c : categories) names.add(c.name);
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names);
            spinnerCategory.setAdapter(adapter);
        });

        btnSelectTags.setOnClickListener(v -> {
            List<Long> currentIds = new ArrayList<>();
            for (Tag t : selectedTags) currentIds.add(t.id);

            TagManagementBottomSheet bottomSheet = new TagManagementBottomSheet(currentIds, tags -> {
                selectedTags.clear();
                selectedTags.addAll(tags);
                renderSelectedTags(chipGroupSelectedTags);
            });
            bottomSheet.show(getSupportFragmentManager(), "TagBottomSheet");
        });

        btnSave.setOnClickListener(v -> {
            String amountStr = edtAmount.getText().toString().trim();
            if (amountStr.isEmpty()) {
                edtAmount.setError("Vui lòng nhập số tiền");
                return;
            }
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                edtAmount.setError("Số tiền phải lớn hơn 0");
                return;
            }
            if (categoryList.isEmpty()) {
                Toast.makeText(this, "Vui lòng tạo danh mục trước", Toast.LENGTH_SHORT).show();
                return;
            }

            Category chosenCategory = categoryList.get(spinnerCategory.getSelectedItemPosition());
            String note = edtNote.getText().toString().trim();
            List<Long> tagIds = new ArrayList<>();
            for (Tag t : selectedTags) tagIds.add(t.id);

            transactionViewModel.saveTransaction(amount, note, chosenCategory.id, selectedType, tagIds, () ->
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Đã lưu giao dịch", Toast.LENGTH_SHORT).show();
                        finish();
                    })
            );
        });
    }

    private void renderSelectedTags(ChipGroup chipGroup) {
        chipGroup.removeAllViews();
        for (Tag tag : selectedTags) {
            Chip chip = new Chip(this);
            chip.setText("#" + tag.name);
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                selectedTags.remove(tag);
                renderSelectedTags(chipGroup);
            });
            chipGroup.addView(chip);
        }
    }
}