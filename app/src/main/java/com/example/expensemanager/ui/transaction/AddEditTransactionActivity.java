package com.example.expensemanager.ui.transaction;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.expensemanager.R;
import com.example.expensemanager.data.local.entity.Category;
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.data.local.entity.Transaction;
import com.example.expensemanager.ui.category.CategoryViewModel;
import com.example.expensemanager.ui.tag.TagManagementBottomSheet;
import com.example.expensemanager.util.Constants;
import com.example.expensemanager.util.DateRanges;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AddEditTransactionActivity extends AppCompatActivity {

    public static final String EXTRA_TRANSACTION_ID = "extra_transaction_id";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final int MAX_AMOUNT_DIGITS = 12; // tối đa 999.999.999.999

    private TransactionViewModel transactionViewModel;
    private CategoryViewModel categoryViewModel;

    private List<Category> categoryList = new ArrayList<>();
    private final List<Tag> selectedTags = new ArrayList<>();
    private String selectedType = Constants.TYPE_EXPENSE;
    private long selectedTimestamp = System.currentTimeMillis();

    private long editingTransactionId = -1L;
    private boolean hasLoadedTransaction = false;
    private Long pendingCategoryId = null;

    private MaterialButtonToggleGroup toggleType;
    private EditText edtAmount;
    private EditText edtNote;
    private Spinner spinnerCategory;
    private Button btnPickDate;
    private Button btnPickTime;
    private ChipGroup chipGroupSelectedTags;
    private Button btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootAddEdit), (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return insets;
        });

        editingTransactionId = getIntent().getLongExtra(EXTRA_TRANSACTION_ID, -1L);
        boolean isEditMode = editingTransactionId > 0;

        transactionViewModel = new ViewModelProvider(this).get(TransactionViewModel.class);
        categoryViewModel = new ViewModelProvider(this).get(CategoryViewModel.class);

        MaterialToolbar toolbar = findViewById(R.id.toolbarAddEditTransaction);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setTitle(isEditMode ? "Sửa giao dịch" : "Thêm giao dịch");

        toggleType = findViewById(R.id.toggleTransactionType);
        edtAmount = findViewById(R.id.edtAmount);
        edtNote = findViewById(R.id.edtNote);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        btnPickDate = findViewById(R.id.btnPickDate);
        btnPickTime = findViewById(R.id.btnPickTime);
        Button btnSelectTags = findViewById(R.id.btnSelectTags);
        chipGroupSelectedTags = findViewById(R.id.chipGroupSelectedTags);
        btnSave = findViewById(R.id.btnSaveTransaction);
        btnSave.setText(isEditMode ? "Cập nhật giao dịch" : "Lưu giao dịch");

        updateDateTimeButtons();

        toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            selectedType = checkedId == R.id.btnTypeExpense
                    ? Constants.TYPE_EXPENSE
                    : Constants.TYPE_INCOME;
            categoryViewModel.setCategoryType(selectedType);
        });

        categoryViewModel.getCategories().observe(this, categories -> {
            categoryList = categories != null ? categories : new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (Category c : categoryList) {
                names.add(c.name);
            }
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this, android.R.layout.simple_spinner_dropdown_item, names);
            spinnerCategory.setAdapter(adapter);
            applyPendingCategorySelection();
        });

        btnPickDate.setOnClickListener(v -> showDatePicker());
        btnPickTime.setOnClickListener(v -> showTimePicker());

        btnSelectTags.setOnClickListener(v -> {
            List<Long> currentIds = new ArrayList<>();
            for (Tag t : selectedTags) currentIds.add(t.id);

            TagManagementBottomSheet bottomSheet = new TagManagementBottomSheet(currentIds, tags -> {
                selectedTags.clear();
                selectedTags.addAll(tags);
                renderSelectedTags();
            });
            bottomSheet.show(getSupportFragmentManager(), "TagBottomSheet");
        });

        btnSave.setOnClickListener(v -> validateAndSave());

        // Gắn bộ định dạng trước khi nạp dữ liệu sửa, để số cũ cũng được chia ngàn
        setupAmountFormatting();

        if (isEditMode) {
            loadTransactionForEdit(editingTransactionId);
        }
    }

    private void loadTransactionForEdit(long transactionId) {
        transactionViewModel.getTransactionById(transactionId).observe(this, details -> {
            if (hasLoadedTransaction || details == null || details.transaction == null) {
                return;
            }
            hasLoadedTransaction = true;
            Transaction tx = details.transaction;

            selectedType = tx.type;
            pendingCategoryId = tx.categoryId;
            selectedTimestamp = tx.timestamp;
            updateDateTimeButtons();

            int targetToggleId = Constants.TYPE_INCOME.equals(tx.type)
                    ? R.id.btnTypeIncome
                    : R.id.btnTypeExpense;
            if (toggleType.getCheckedButtonId() != targetToggleId) {
                toggleType.check(targetToggleId);
            } else {
                categoryViewModel.setCategoryType(selectedType);
            }

            edtAmount.setText(String.valueOf(Math.round(tx.amount)));
            edtNote.setText(tx.note != null ? tx.note : "");

            selectedTags.clear();
            if (details.tags != null) {
                selectedTags.addAll(details.tags);
            }
            renderSelectedTags();
            applyPendingCategorySelection();
        });
    }

    private void applyPendingCategorySelection() {
        if (pendingCategoryId == null || categoryList.isEmpty()) {
            return;
        }
        for (int i = 0; i < categoryList.size(); i++) {
            if (categoryList.get(i).id == pendingCategoryId) {
                spinnerCategory.setSelection(i);
                pendingCategoryId = null;
                return;
            }
        }
    }

    private void showDatePicker() {
        LocalDateTime dateTime = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(selectedTimestamp), DateRanges.ZONE);
        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    LocalDateTime updated = dateTime
                            .withYear(year)
                            .withMonth(month + 1)
                            .withDayOfMonth(dayOfMonth);
                    selectedTimestamp = updated.atZone(DateRanges.ZONE).toInstant().toEpochMilli();
                    updateDateTimeButtons();
                },
                dateTime.getYear(),
                dateTime.getMonthValue() - 1,
                dateTime.getDayOfMonth()
        ).show();
    }

    private void showTimePicker() {
        LocalDateTime dateTime = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(selectedTimestamp), DateRanges.ZONE);
        new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    LocalDateTime updated = dateTime
                            .withHour(hourOfDay)
                            .withMinute(minute)
                            .withSecond(0)
                            .withNano(0);
                    selectedTimestamp = updated.atZone(DateRanges.ZONE).toInstant().toEpochMilli();
                    updateDateTimeButtons();
                },
                dateTime.getHour(),
                dateTime.getMinute(),
                true
        ).show();
    }

    private void updateDateTimeButtons() {
        LocalDateTime dateTime = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(selectedTimestamp), DateRanges.ZONE);
        btnPickDate.setText(DATE_FORMAT.format(dateTime));
        btnPickTime.setText(TIME_FORMAT.format(dateTime));
    }

    private void validateAndSave() {
        edtAmount.setError(null);
        String amountStr = edtAmount.getText().toString().replaceAll("[^\\d]", "");
        if (amountStr.isEmpty()) {
            edtAmount.setError("Vui lòng nhập số tiền");
            edtAmount.requestFocus();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            edtAmount.setError("Số tiền không hợp lệ");
            edtAmount.requestFocus();
            return;
        }

        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            edtAmount.setError("Số tiền phải lớn hơn 0");
            edtAmount.requestFocus();
            return;
        }

        if (amount > 999_999_999_999d) {
            edtAmount.setError("Số tiền quá lớn");
            edtAmount.requestFocus();
            return;
        }

        int selectedPos = spinnerCategory.getSelectedItemPosition();
        if (categoryList.isEmpty() || selectedPos < 0 || selectedPos >= categoryList.size()) {
            Toast.makeText(this, "Vui lòng chọn danh mục hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }

        Category chosenCategory = categoryList.get(selectedPos);
        String note = edtNote.getText().toString().trim();
        List<Long> tagIds = new ArrayList<>();
        for (Tag t : selectedTags) {
            tagIds.add(t.id);
        }

        btnSave.setEnabled(false);
        Runnable onSuccess = () -> runOnUiThread(() -> {
            Toast.makeText(
                    this,
                    editingTransactionId > 0 ? "Đã cập nhật giao dịch" : "Đã lưu giao dịch",
                    Toast.LENGTH_SHORT
            ).show();
            finish();
        });

        if (editingTransactionId > 0) {
            transactionViewModel.updateTransaction(
                    editingTransactionId,
                    amount,
                    note,
                    chosenCategory.id,
                    selectedType,
                    selectedTimestamp,
                    tagIds,
                    onSuccess);
        } else {
            transactionViewModel.saveTransaction(
                    amount,
                    note,
                    chosenCategory.id,
                    selectedType,
                    selectedTimestamp,
                    tagIds,
                    onSuccess);
        }
    }

    private void renderSelectedTags() {
        chipGroupSelectedTags.removeAllViews();
        for (Tag tag : selectedTags) {
            Chip chip = new Chip(this);
            chip.setText("#" + tag.name);
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                selectedTags.remove(tag);
                renderSelectedTags();
            });
            chipGroupSelectedTags.addView(chip);
        }
    }

    /**
     * Tự chia ngàn khi gõ số tiền: 30000 -> 30.000, 1500000 -> 1.500.000.
     * Giữ con trỏ đúng chỗ khi người dùng sửa số ở giữa.
     */
    private void setupAmountFormatting() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("vi", "VN"));
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,###", symbols);

        edtAmount.addTextChangedListener(new TextWatcher() {
            private boolean selfChange = false;
            private String lastFormatted = "";

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (selfChange) return;

                String raw = s.toString();
                android.util.Log.d("AMOUNT_WATCHER", "raw=" + raw);

                int cursor = edtAmount.getSelectionEnd();
                if (cursor < 0) cursor = raw.length();

                int digitsBeforeCursor = 0;
                for (int i = 0; i < Math.min(cursor, raw.length()); i++) {
                    if (Character.isDigit(raw.charAt(i))) digitsBeforeCursor++;
                }

                String digits = raw.replaceAll("[^\\d]", "");
                int firstNonZero = 0;
                while (firstNonZero < digits.length() - 1 && digits.charAt(firstNonZero) == '0') {
                    firstNonZero++;
                }
                digitsBeforeCursor = Math.max(0, digitsBeforeCursor - firstNonZero);
                digits = digits.substring(firstNonZero);

                String formatted;
                if (digits.isEmpty()) {
                    formatted = "";
                } else if (digits.length() > MAX_AMOUNT_DIGITS) {
                    formatted = lastFormatted;
                    digitsBeforeCursor = lastFormatted.replaceAll("[^\\d]", "").length();
                } else {
                    formatted = formatter.format(Long.parseLong(digits));
                }

                if (!formatted.equals(raw)) {
                    selfChange = true;
                    edtAmount.setText(formatted);
                    selfChange = false;
                }
                lastFormatted = formatted;

                int newCursor = 0;
                int seen = 0;
                while (newCursor < formatted.length() && seen < digitsBeforeCursor) {
                    if (Character.isDigit(formatted.charAt(newCursor))) seen++;
                    newCursor++;
                }
                edtAmount.setSelection(Math.min(newCursor, edtAmount.getText().length()));
            }
        });
    }
}