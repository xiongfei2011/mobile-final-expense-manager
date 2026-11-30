package com.example.expensemanager;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.expensemanager.data.local.entity.Tag;
import com.example.expensemanager.ui.category.CategoryActivity;
import com.example.expensemanager.ui.tag.TagViewModel;
import com.example.expensemanager.ui.transaction.AddEditTransactionActivity;
import com.example.expensemanager.ui.transaction.TransactionAdapter;
import com.example.expensemanager.ui.transaction.TransactionViewModel;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class MainActivity extends AppCompatActivity {

    private TransactionViewModel transactionViewModel;
    private TagViewModel tagViewModel;
    private TransactionAdapter transactionAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        transactionViewModel = new ViewModelProvider(this).get(TransactionViewModel.class);
        tagViewModel = new ViewModelProvider(this).get(TagViewModel.class);

        Button btnManageCategories = findViewById(R.id.btnOpenCategories);
        ChipGroup chipGroupFilter = findViewById(R.id.chipGroupFilterTags);
        RecyclerView rvTransactions = findViewById(R.id.rvTransactions);
        FloatingActionButton fabAddTx = findViewById(R.id.fabAddTransaction);

        transactionAdapter = new TransactionAdapter((transactionId, tagId) ->
                tagViewModel.detachTagFromTransaction(transactionId, tagId)
        );
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        rvTransactions.setAdapter(transactionAdapter);

        transactionViewModel.getDisplayedTransactions().observe(this, transactions ->
                transactionAdapter.submitList(transactions)
        );

        tagViewModel.getAllTags().observe(this, tags -> {
            chipGroupFilter.removeAllViews();

            Chip allChip = new Chip(this);
            allChip.setText("Tất cả");
            allChip.setCheckable(true);
            allChip.setChecked(true);
            allChip.setOnClickListener(v -> transactionViewModel.filterByTag(null));
            chipGroupFilter.addView(allChip);

            for (Tag tag : tags) {
                Chip tagChip = new Chip(this);
                tagChip.setText("#" + tag.name);
                tagChip.setCheckable(true);
                tagChip.setOnClickListener(v -> transactionViewModel.filterByTag(tag.id));
                chipGroupFilter.addView(tagChip);
            }
        });

        btnManageCategories.setOnClickListener(v ->
                startActivity(new Intent(this, CategoryActivity.class))
        );

        fabAddTx.setOnClickListener(v ->
                startActivity(new Intent(this, AddEditTransactionActivity.class))
        );
    }
}