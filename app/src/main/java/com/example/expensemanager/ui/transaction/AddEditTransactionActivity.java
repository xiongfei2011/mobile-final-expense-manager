package com.example.expensemanager.ui.transaction;

import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.os.BundleCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.model.TransactionWithDetails;
import com.example.expensemanager.data.repository.ExchangeRateRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.budget.BudgetNotifier;
import com.example.expensemanager.ui.category.CategoryViewModel;
import com.example.expensemanager.ui.tag.TagManagementBottomSheet;
import com.example.expensemanager.ui.tag.TagViewModel;
import com.example.expensemanager.util.DateRanges;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputLayout;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AddEditTransactionActivity extends AppCompatActivity {
    /** The id of the transaction to edit; absent to add a new one. */
    public static final String EXTRA_TRANSACTION_ID = "transaction_id";
    private static final String KEY_DATE = "selected_date";
    private static final String KEY_RECEIPT_PHOTO = "receipt_photo";
    private static final String KEY_CURRENCY = "selected_currency";
    private static final String KEY_MANUAL_CATEGORY = "manual_category";
    private static final String KEY_SELECTED_CATEGORY_ID = "selected_category_id";

    private TransactionViewModel transactionViewModel;
    private CategoryViewModel categoryViewModel;

    private List<CategoryEntity> categoryList = new ArrayList<>();
    private List<TagEntity> allTags = new ArrayList<>();
    private final ArrayList<String> selectedTagIds = new ArrayList<>();
    private Map<String, ExchangeRateEntity> ratesByCurrency = new HashMap<>();

    private String selectedCurrency = MoneyUtils.VND;
    private boolean userSelectedCategoryManually;
    @Nullable
    private String selectedCategoryId;
    @Nullable
    private String autoAppliedCategoryId;
    @Nullable
    private CategoryEntity suggestedCategory;
    private int programmaticCategoryTarget = -1;
    private boolean fetchingRates;
    @Nullable
    private String editingId;
    /** The saved transaction being edited, once loaded. */
    @Nullable
    private TransactionEntity editing;
    private long selectedDate = System.currentTimeMillis();

    private TextInputLayout tilAmount;
    private EditText edtAmount;
    private EditText edtNote;
    private Spinner spinnerCategory;
    private Spinner spinnerCurrency;
    private Chip chipCategorySuggestion;
    private LinearLayout layoutExchangeRate;
    private TextView tvExchangeRateInfo;
    private Button btnRefreshRates;
    private Button btnPickDate;

    /** The phone's own speech screen: no microphone permission needed here. */
    private final ActivityResultLauncher<Intent> voiceInput = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    return;
                }
                ArrayList<String> heard = result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (heard != null && !heard.isEmpty()) {
                    fill(VoiceParser.parse(heard.get(0)), R.string.tx_voice_no_amount);
                }
            });
    /** Where the camera app saves the receipt; kept across rotation because the camera may outlive us. */
    @Nullable
    private Uri receiptPhoto;
    /** The phone's camera app writes into our cache through the FileProvider: no camera permission needed. */
    private final ActivityResultLauncher<Uri> takeReceipt = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), saved -> {
                if (saved && receiptPhoto != null) {
                    readReceipt(receiptPhoto, true);
                }
            });
    /** The system photo picker: no storage permission needed. */
    private final ActivityResultLauncher<PickVisualMediaRequest> pickReceipt = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    readReceipt(uri, false);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        transactionViewModel = new ViewModelProvider(this).get(TransactionViewModel.class);
        categoryViewModel = new ViewModelProvider(this).get(CategoryViewModel.class);
        if (savedInstanceState != null) {
            List<String> saved = savedInstanceState.getStringArrayList(TagManagementBottomSheet.KEY_TAG_IDS);
            if (saved != null) {
                selectedTagIds.addAll(saved);
            }
            selectedCurrency = savedInstanceState.getString(KEY_CURRENCY, MoneyUtils.VND);
            userSelectedCategoryManually = savedInstanceState.getBoolean(KEY_MANUAL_CATEGORY, false);
            selectedCategoryId = savedInstanceState.getString(KEY_SELECTED_CATEGORY_ID);
            selectedDate = savedInstanceState.getLong(KEY_DATE, selectedDate);
            receiptPhoto = BundleCompat.getParcelable(savedInstanceState, KEY_RECEIPT_PHOTO, Uri.class);
        }
        editingId = getIntent().getStringExtra(EXTRA_TRANSACTION_ID);
        if (editingId != null) {
            setTitle(R.string.tx_edit_title);
        }

        MaterialButtonToggleGroup toggleType = findViewById(R.id.toggleTransactionType);
        tilAmount = findViewById(R.id.tilAmount);
        edtAmount = findViewById(R.id.edtAmount);
        edtNote = findViewById(R.id.edtNote);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        spinnerCurrency = findViewById(R.id.spinnerCurrency);
        chipCategorySuggestion = findViewById(R.id.chipCategorySuggestion);
        layoutExchangeRate = findViewById(R.id.layoutExchangeRate);
        tvExchangeRateInfo = findViewById(R.id.tvExchangeRateInfo);
        btnRefreshRates = findViewById(R.id.btnRefreshRates);
        Button btnSelectTags = findViewById(R.id.btnSelectTags);
        ChipGroup chipGroupSelectedTags = findViewById(R.id.chipGroupSelectedTags);
        Button btnSave = findViewById(R.id.btnSaveTransaction);
        btnPickDate = findViewById(R.id.btnPickDate);
        btnPickDate.setOnClickListener(v -> pickDate());
        findViewById(R.id.btnVoiceInput).setOnClickListener(v -> startVoiceInput());
        findViewById(R.id.btnScanReceipt).setOnClickListener(v -> chooseReceipt());
        updateDateButton();

        setupCurrencySpinner();
        btnRefreshRates.setOnClickListener(v -> refreshRates(true));

        edtAmount.addTextChangedListener(new SimpleWatcher(this::updateExchangeRateUi));
        edtNote.addTextChangedListener(new SimpleWatcher(this::updateCategorySuggestion));

        chipCategorySuggestion.setOnClickListener(v -> {
            if (suggestedCategory == null) {
                return;
            }
            userSelectedCategoryManually = false;
            autoAppliedCategoryId = suggestedCategory.id;
            selectedCategoryId = suggestedCategory.id;
            selectCategoryInSpinner(indexOfCategory(suggestedCategory.id));
            updateSuggestionChip();
        });

        spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == programmaticCategoryTarget) {
                    programmaticCategoryTarget = -1;
                    return;
                }
                if (position < 0 || position >= categoryList.size()) {
                    return;
                }
                String pickedId = categoryList.get(position).id;
                selectedCategoryId = pickedId;
                if (!pickedId.equals(autoAppliedCategoryId)) {
                    userSelectedCategoryManually = true;
                }
                updateSuggestionChip();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        toggleType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            String nextType = checkedId == R.id.btnTypeExpense
                    ? TransactionType.EXPENSE : TransactionType.INCOME;
            if (!nextType.equals(categoryViewModel.getCurrentTypeValue())) {
                userSelectedCategoryManually = false;
                selectedCategoryId = null;
                autoAppliedCategoryId = null;
                categoryViewModel.setCategoryType(nextType);
            }
        });

        categoryViewModel.getCategories().observe(this, categories -> {
            categoryList = categories;
            List<String> names = new ArrayList<>();
            for (CategoryEntity c : categories) {
                names.add(c.name);
            }
            int restoredIndex = indexOfCategory(selectedCategoryId);
            suggestedCategory = CategorySuggester.suggest(
                    edtNote.getText() != null ? edtNote.getText().toString() : null,
                    categoryViewModel.getCurrentTypeValue(), categoryList);

            int targetIndex = 0;
            if (restoredIndex >= 0) {
                targetIndex = restoredIndex;
            } else if (suggestedCategory != null && !userSelectedCategoryManually) {
                targetIndex = Math.max(0, indexOfCategory(suggestedCategory.id));
                autoAppliedCategoryId = suggestedCategory.id;
                selectedCategoryId = suggestedCategory.id;
            } else if (!categoryList.isEmpty()) {
                selectedCategoryId = categoryList.get(0).id;
            }

            programmaticCategoryTarget = categoryList.isEmpty() ? -1 : targetIndex;
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this, android.R.layout.simple_spinner_dropdown_item, names);
            spinnerCategory.setAdapter(adapter);
            if (!categoryList.isEmpty()) {
                spinnerCategory.setSelection(targetIndex);
            }
            updateSuggestionChip();
        });

        transactionViewModel.observeExchangeRates().observe(this, rates -> {
            ratesByCurrency = ExchangeRateRepository.toMap(rates);
            updateExchangeRateUi();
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
                    if (ids != null) {
                        selectedTagIds.addAll(ids);
                    }
                    renderSelectedTags(chipGroupSelectedTags);
                });

        btnSelectTags.setOnClickListener(v -> TagManagementBottomSheet
                .newInstance(new ArrayList<>(selectedTagIds))
                .show(getSupportFragmentManager(), "TagBottomSheet"));

        btnSave.setOnClickListener(v -> saveTransaction());

        if (editingId != null) {
            boolean restored = savedInstanceState != null;
            transactionViewModel.getTransaction(editingId).observe(this, item -> {
                if (editing != null) {
                    return; // loaded once; later emissions are this screen's own save
                }
                if (item == null) {
                    Toast.makeText(this, R.string.tx_not_found, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                editing = item.transaction;
                if (!restored) {
                    fillForm(item, toggleType, chipGroupSelectedTags);
                }
            });
        }
    }

    /** Puts a saved transaction into the form; after rotation the views keep their own state instead. */
    private void fillForm(TransactionWithDetails item, MaterialButtonToggleGroup toggleType, ChipGroup tagChips) {
        TransactionEntity tx = item.transaction;
        selectedDate = tx.date;
        updateDateButton();
        selectedCurrency = tx.currency;
        spinnerCurrency.setSelection(Math.max(0, MoneyUtils.SUPPORTED_CURRENCIES.indexOf(tx.currency)));
        applyCurrencyInputMode();
        // The type first: its listener clears the chosen category.
        toggleType.check(TransactionType.INCOME.equals(tx.type) ? R.id.btnTypeIncome : R.id.btnTypeExpense);
        userSelectedCategoryManually = true;
        selectedCategoryId = tx.categoryId;
        selectCategoryInSpinner(indexOfCategory(tx.categoryId));
        edtAmount.setText(BigDecimal.valueOf(tx.amount, MoneyUtils.fractionDigits(tx.currency)).toPlainString());
        edtNote.setText(tx.note);
        selectedTagIds.clear();
        if (item.tags != null) {
            for (TagEntity tag : item.tags) {
                selectedTagIds.add(tag.id);
            }
        }
        renderSelectedTags(tagChips);
    }

    private void pickDate() {
        ZonedDateTime current = Instant.ofEpochMilli(selectedDate).atZone(DateRanges.ZONE);
        new DatePickerDialog(this, (view, year, month, day) -> {
            // Keeps the time of day; only the day changes.
            selectedDate = current.with(LocalDate.of(year, month + 1, day)).toInstant().toEpochMilli();
            updateDateButton();
        }, current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth()).show();
    }

    private void startVoiceInput() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, getString(R.string.tx_voice_language))
                .putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.tx_voice_prompt));
        try {
            voiceInput.launch(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.tx_voice_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    private void chooseReceipt() {
        String[] sources = {getString(R.string.tx_scan_camera), getString(R.string.tx_scan_gallery)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.tx_scan_receipt)
                .setItems(sources, (dialog, which) -> {
                    if (which == 0) {
                        takeReceiptPhoto();
                    } else {
                        pickReceipt.launch(new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build());
                    }
                })
                .show();
    }

    private void takeReceiptPhoto() {
        File folder = new File(getCacheDir(), "receipts");
        if (!folder.isDirectory() && !folder.mkdirs()) {
            Toast.makeText(this, R.string.tx_scan_failed, Toast.LENGTH_LONG).show();
            return;
        }
        receiptPhoto = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider",
                new File(folder, "receipt.jpg"));
        try {
            takeReceipt.launch(receiptPhoto);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.tx_scan_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    /** Reads the photo on the phone with ML Kit, then fills the form like voice input does. */
    private void readReceipt(Uri photo, boolean ownPhoto) {
        InputImage image;
        try {
            image = InputImage.fromFilePath(this, photo);
        } catch (IOException e) {
            Toast.makeText(this, R.string.tx_scan_failed, Toast.LENGTH_LONG).show();
            return;
        }
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        recognizer.process(image)
                .addOnSuccessListener(this, text -> {
                    List<ReceiptParser.Line> lines = new ArrayList<>();
                    for (Text.TextBlock block : text.getTextBlocks()) {
                        for (Text.Line line : block.getLines()) {
                            Rect box = line.getBoundingBox();
                            lines.add(new ReceiptParser.Line(line.getText(),
                                    box == null ? 0 : box.top, box == null ? 0 : box.bottom));
                        }
                    }
                    fill(ReceiptParser.parse(lines), R.string.tx_scan_no_amount);
                })
                .addOnFailureListener(this, e ->
                        Toast.makeText(this, R.string.tx_scan_failed, Toast.LENGTH_LONG).show())
                .addOnCompleteListener(done -> {
                    recognizer.close();
                    if (ownPhoto) {
                        // A receipt is personal: do not keep the photo once it is read.
                        //noinspection ResultOfMethodCallIgnored
                        new File(new File(getCacheDir(), "receipts"), "receipt.jpg").delete();
                    }
                });
    }

    /** Fills the amount (in đồng) and the note; the note then suggests a category as if typed. */
    private void fill(VoiceParser.Result result, @StringRes int noAmount) {
        if (result.amountVnd > 0) {
            if (!MoneyUtils.VND.equals(selectedCurrency)) {
                selectedCurrency = MoneyUtils.VND;
                applyCurrencyInputMode();
                spinnerCurrency.setSelection(MoneyUtils.SUPPORTED_CURRENCIES.indexOf(MoneyUtils.VND));
            }
            edtAmount.setText(String.valueOf(result.amountVnd));
        } else {
            Toast.makeText(this, noAmount, Toast.LENGTH_LONG).show();
        }
        if (!result.note.isEmpty()) {
            edtNote.setText(result.note);
        }
    }

    private void updateDateButton() {
        btnPickDate.setText(getString(R.string.tx_date_label, DateRanges.formatDateTime(selectedDate)));
    }

    private void setupCurrencySpinner() {
        ArrayAdapter<String> currencyAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, MoneyUtils.SUPPORTED_CURRENCIES);
        spinnerCurrency.setAdapter(currencyAdapter);
        int initialIndex = Math.max(0, MoneyUtils.SUPPORTED_CURRENCIES.indexOf(selectedCurrency));
        spinnerCurrency.setSelection(initialIndex);
        applyCurrencyInputMode();
        spinnerCurrency.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String chosen = MoneyUtils.SUPPORTED_CURRENCIES.get(position);
                if (!chosen.equals(selectedCurrency)) {
                    selectedCurrency = chosen;
                    applyCurrencyInputMode();
                    updateExchangeRateUi();
                    if (!MoneyUtils.VND.equals(selectedCurrency)
                            && ratesByCurrency.get(selectedCurrency) == null) {
                        refreshRates(false);
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void applyCurrencyInputMode() {
        tilAmount.setHint(getString(R.string.tx_amount_hint, selectedCurrency));
        int digits = MoneyUtils.fractionDigits(selectedCurrency);
        edtAmount.setInputType(digits > 0
                ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                : InputType.TYPE_CLASS_NUMBER);
    }

    private void refreshRates(boolean showToast) {
        if (fetchingRates) {
            return;
        }
        fetchingRates = true;
        btnRefreshRates.setEnabled(false);
        updateExchangeRateUi();
        transactionViewModel.refreshExchangeRates(new RepositoryCallback<Long>() {
            @Override
            public void onSuccess(Long result) {
                fetchingRates = false;
                btnRefreshRates.setEnabled(true);
                if (showToast) {
                    Toast.makeText(AddEditTransactionActivity.this,
                            R.string.tx_rate_updated, Toast.LENGTH_SHORT).show();
                }
                updateExchangeRateUi();
            }

            @Override
            public void onError(Exception error) {
                fetchingRates = false;
                btnRefreshRates.setEnabled(true);
                if (showToast) {
                    Toast.makeText(AddEditTransactionActivity.this,
                            R.string.tx_rate_update_failed, Toast.LENGTH_LONG).show();
                }
                updateExchangeRateUi();
            }
        });
    }

    private void updateExchangeRateUi() {
        if (MoneyUtils.VND.equals(selectedCurrency)) {
            layoutExchangeRate.setVisibility(View.GONE);
            return;
        }
        layoutExchangeRate.setVisibility(View.VISIBLE);
        ExchangeRateEntity rate = ratesByCurrency.get(selectedCurrency);
        if (rate == null) {
            tvExchangeRateInfo.setText(fetchingRates
                    ? getString(R.string.tx_rate_loading, selectedCurrency)
                    : getString(R.string.tx_rate_missing, selectedCurrency));
            tvExchangeRateInfo.setTextColor(ContextCompat.getColor(
                    this, fetchingRates ? R.color.on_surface_variant : R.color.expense));
            return;
        }

        String updated = DateRanges.formatDateTime(rate.updatedAt);
        long typed = MoneyUtils.parseAmount(
                edtAmount.getText() != null ? edtAmount.getText().toString() : null, selectedCurrency);
        StringBuilder message = new StringBuilder();
        if (typed > 0) {
            long vnd = MoneyUtils.toVnd(typed, selectedCurrency, rate.rateToVnd);
            message.append(getString(R.string.tx_rate_preview,
                    selectedCurrency, rate.rateToVnd, MoneyUtils.formatVND(vnd), updated));
        } else {
            message.append(getString(R.string.tx_rate_info, selectedCurrency, rate.rateToVnd, updated));
        }
        boolean stale = ExchangeRateRepository.isStale(rate, System.currentTimeMillis());
        if (stale) {
            message.append(getString(R.string.tx_rate_stale_suffix));
        }
        tvExchangeRateInfo.setText(message.toString());
        tvExchangeRateInfo.setTextColor(ContextCompat.getColor(
                this, stale ? R.color.warning : R.color.on_surface_variant));
    }

    private void updateCategorySuggestion() {
        String note = edtNote.getText() != null ? edtNote.getText().toString() : null;
        suggestedCategory = CategorySuggester.suggest(
                note, categoryViewModel.getCurrentTypeValue(), categoryList);
        if (suggestedCategory != null && !userSelectedCategoryManually) {
            autoAppliedCategoryId = suggestedCategory.id;
            selectedCategoryId = suggestedCategory.id;
            selectCategoryInSpinner(indexOfCategory(suggestedCategory.id));
        }
        updateSuggestionChip();
    }

    private void updateSuggestionChip() {
        if (suggestedCategory == null) {
            chipCategorySuggestion.setVisibility(View.GONE);
            return;
        }
        chipCategorySuggestion.setVisibility(View.VISIBLE);
        boolean applied = suggestedCategory.id.equals(currentSelectedCategoryId());
        chipCategorySuggestion.setText(getString(
                applied ? R.string.tx_category_suggested_applied : R.string.tx_category_suggested_tap,
                suggestedCategory.name));
    }

    @Nullable
    private String currentSelectedCategoryId() {
        int pos = spinnerCategory.getSelectedItemPosition();
        return pos >= 0 && pos < categoryList.size() ? categoryList.get(pos).id : selectedCategoryId;
    }

    private int indexOfCategory(@Nullable String id) {
        if (id == null) {
            return -1;
        }
        for (int i = 0; i < categoryList.size(); i++) {
            if (id.equals(categoryList.get(i).id)) {
                return i;
            }
        }
        return -1;
    }

    private void selectCategoryInSpinner(int index) {
        if (index < 0 || index >= categoryList.size()) {
            return;
        }
        if (spinnerCategory.getSelectedItemPosition() != index) {
            programmaticCategoryTarget = index;
            spinnerCategory.setSelection(index);
        }
    }

    private void saveTransaction() {
        if (editingId != null && editing == null) {
            return; // still loading the transaction
        }
        String amountText = edtAmount.getText() != null ? edtAmount.getText().toString() : "";
        long amount = MoneyUtils.parseAmount(amountText, selectedCurrency);
        if (amount <= 0) {
            int digits = MoneyUtils.fractionDigits(selectedCurrency);
            edtAmount.setError(digits == 0
                    ? getString(R.string.tx_amount_invalid_int)
                    : getString(R.string.tx_amount_invalid_decimal, digits));
            return;
        }
        if (categoryList.isEmpty()) {
            Toast.makeText(this, R.string.tx_need_category, Toast.LENGTH_SHORT).show();
            return;
        }

        long amountVnd;
        if (editing != null && editing.amount == amount && editing.currency.equals(selectedCurrency)) {
            amountVnd = editing.amountVnd; // the same amount keeps the rate it was saved with
        } else if (MoneyUtils.VND.equals(selectedCurrency)) {
            amountVnd = amount;
        } else {
            ExchangeRateEntity rate = ratesByCurrency.get(selectedCurrency);
            if (rate == null) {
                Toast.makeText(this, getString(R.string.tx_rate_required_to_save, selectedCurrency),
                        Toast.LENGTH_LONG).show();
                updateExchangeRateUi();
                return;
            }
            amountVnd = MoneyUtils.toVnd(amount, selectedCurrency, rate.rateToVnd);
        }

        TransactionEntity transaction = new TransactionEntity();
        if (editing != null) {
            transaction.id = editing.id;
            transaction.isHidden = editing.isHidden;
        }
        transaction.type = categoryViewModel.getCurrentTypeValue();
        transaction.categoryId = categoryList.get(spinnerCategory.getSelectedItemPosition()).id;
        transaction.amount = amount;
        transaction.currency = selectedCurrency;
        transaction.amountVnd = amountVnd;
        String note = edtNote.getText() != null ? edtNote.getText().toString().trim() : "";
        transaction.note = note.isEmpty() ? null : note;
        transaction.date = selectedDate;
        List<String> tagIds = new ArrayList<>();
        for (TagEntity t : allTags) {
            if (selectedTagIds.contains(t.id)) {
                tagIds.add(t.id); // skips tags deleted meanwhile
            }
        }

        RepositoryCallback<TransactionEntity> done = new RepositoryCallback<TransactionEntity>() {
            @Override
            public void onSuccess(TransactionEntity result) {
                BudgetNotifier.checkAfterSave(AddEditTransactionActivity.this, result);
                UnusualExpense.checkAfterSave(AddEditTransactionActivity.this, result);
                Toast.makeText(AddEditTransactionActivity.this, R.string.tx_saved, Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(AddEditTransactionActivity.this, error.getMessage(), Toast.LENGTH_LONG).show();
            }
        };
        if (editing != null) {
            transactionViewModel.updateTransaction(transaction, tagIds, done);
        } else {
            transactionViewModel.saveTransaction(transaction, tagIds, done);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(TagManagementBottomSheet.KEY_TAG_IDS, selectedTagIds);
        outState.putString(KEY_CURRENCY, selectedCurrency);
        outState.putBoolean(KEY_MANUAL_CATEGORY, userSelectedCategoryManually);
        outState.putString(KEY_SELECTED_CATEGORY_ID, currentSelectedCategoryId());
        outState.putLong(KEY_DATE, selectedDate);
        outState.putParcelable(KEY_RECEIPT_PHOTO, receiptPhoto);
    }

    private void renderSelectedTags(ChipGroup chipGroup) {
        chipGroup.removeAllViews();
        for (TagEntity tag : allTags) {
            if (!selectedTagIds.contains(tag.id)) {
                continue;
            }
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

    private static final class SimpleWatcher implements TextWatcher {
        private final Runnable onChanged;

        SimpleWatcher(Runnable onChanged) {
            this.onChanged = onChanged;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            onChanged.run();
        }
    }
}
