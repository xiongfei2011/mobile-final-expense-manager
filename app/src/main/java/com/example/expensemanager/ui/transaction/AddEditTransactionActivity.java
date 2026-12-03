package com.example.expensemanager.ui.transaction;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.example.expensemanager.R;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.category.CategoryViewModel;
import com.example.expensemanager.ui.tag.TagManagementBottomSheet;
import com.example.expensemanager.ui.tag.TagViewModel;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.ArrayList;
import java.util.List;

public class AddEditTransactionActivity extends AppCompatActivity {

    private TransactionViewModel transactionViewModel;
    private CategoryViewModel categoryViewModel;

    private List<CategoryEntity> categoryList = new ArrayList<>();
    private List<TagEntity> allTags = new ArrayList<>();
    private final ArrayList<String> selectedTagIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        transactionViewModel = new ViewModelProvider(this).get(TransactionViewModel.class);
        categoryViewModel = new ViewModelProvider(this).get(CategoryViewModel.class);
        if (savedInstanceState != null) {
            List<String> saved = savedInstanceState.getStringArrayList(TagManagementBottomSheet.KEY_TAG_IDS);
            if (saved != null) selectedTagIds.addAll(saved);
        }

        MaterialButtonToggleGroup toggleType = findViewById(R.id.toggleTransactionType);
        EditText edtAmount = findViewById(R.id.edtAmount);
        EditText edtNote = findViewById(R.id.edtNote);
        Spinner spinnerCategory = findViewById(R.id.spinnerCategory);
        Button btnSelectTags = findViewById(R.id.btnSelectTags);
        ChipGroup chipGroupSelectedTags = findViewById(R.id.chipGroupSelectedTags);
        Button btnSave = findViewById(R.id.btnSaveTransaction);

        toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            // The ViewModel keeps the type across rotation, so it is the one source of truth.
            categoryViewModel.setCategoryType(checkedId == R.id.btnTypeExpense
                    ? TransactionType.EXPENSE : TransactionType.INCOME);
        });

        categoryViewModel.getCategories().observe(this, categories -> {
            categoryList = categories;
            List<String> names = new ArrayList<>();
            for (CategoryEntity c : categories) names.add(c.name);
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names);
            spinnerCategory.setAdapter(adapter);
        });

        new ViewModelProvider(this).get(TagViewModel.class).getAllTags().observe(this, tags -> {
            allTags = tags;
            renderSelectedTags(chipGroupSelectedTags);
        });

        // Registered on every onCreate, so a sheet that outlived a rotation still reaches this screen.
        getSupportFragmentManager().setFragmentResultListener(TagManagementBottomSheet.RESULT_KEY, this,
                (key, result) -> {
                    List<String> ids = result.getStringArrayList(TagManagementBottomSheet.KEY_TAG_IDS);
                    selectedTagIds.clear();
                    if (ids != null) selectedTagIds.addAll(ids);
                    renderSelectedTags(chipGroupSelectedTags);
                });

        btnSelectTags.setOnClickListener(v -> TagManagementBottomSheet
                .newInstance(new ArrayList<>(selectedTagIds))
                .show(getSupportFragmentManager(), "TagBottomSheet"));

        btnSave.setOnClickListener(v -> {
            long amount = parseAmount(edtAmount.getText().toString().trim());
            if (amount <= 0) {
                edtAmount.setError("Số tiền phải là số nguyên lớn hơn 0");
                return;
            }
            if (categoryList.isEmpty()) {
                Toast.makeText(this, "Vui lòng tạo danh mục trước", Toast.LENGTH_SHORT).show();
                return;
            }

            TransactionEntity transaction = new TransactionEntity();
            transaction.type = categoryViewModel.getCurrentTypeValue();
            transaction.categoryId = categoryList.get(spinnerCategory.getSelectedItemPosition()).id;
            transaction.amount = amount; // VND has no smaller unit, so the amount is whole đồng
            String note = edtNote.getText().toString().trim();
            transaction.note = note.isEmpty() ? null : note;
            transaction.date = System.currentTimeMillis();
            List<String> tagIds = new ArrayList<>();
            for (TagEntity t : allTags) {
                if (selectedTagIds.contains(t.id)) tagIds.add(t.id); // skips tags deleted meanwhile
            }

            transactionViewModel.saveTransaction(transaction, tagIds, new RepositoryCallback<TransactionEntity>() {
                @Override
                public void onSuccess(TransactionEntity result) {
                    Toast.makeText(AddEditTransactionActivity.this, "Đã lưu giao dịch", Toast.LENGTH_SHORT).show();
                    finish();
                }

                @Override
                public void onError(Exception error) {
                    Toast.makeText(AddEditTransactionActivity.this, error.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    /** The amount in whole đồng, or 0 when the text is empty, not a number or too large. */
    static long parseAmount(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(TagManagementBottomSheet.KEY_TAG_IDS, selectedTagIds);
    }

    private void renderSelectedTags(ChipGroup chipGroup) {
        chipGroup.removeAllViews();
        for (TagEntity tag : allTags) {
            if (!selectedTagIds.contains(tag.id)) continue;
            Chip chip = new Chip(this);
            chip.setText("#" + tag.name);
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                selectedTagIds.remove(tag.id);
                renderSelectedTags(chipGroup);
            });
            chipGroup.addView(chip);
        }
    }
}
