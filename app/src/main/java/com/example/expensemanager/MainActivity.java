package com.example.expensemanager;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.ui.budget.BudgetScreen;
import com.example.expensemanager.ui.budget.SharedBudgetScreen;
import com.example.expensemanager.ui.chat.ChatScreen;
import com.example.expensemanager.ui.category.CategoryActivity;
import com.example.expensemanager.ui.dashboard.DashboardScreen;
import com.example.expensemanager.ui.debt.DebtScreen;
import com.example.expensemanager.ui.group.GroupScreen;
import com.example.expensemanager.ui.reminder.ReminderScreen;
import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.ui.navigation.Screen;
import com.example.expensemanager.ui.report.ReportScreen;
import com.example.expensemanager.ui.settings.SettingsScreen;
import com.example.expensemanager.ui.tag.TagViewModel;
import com.example.expensemanager.ui.transaction.AddEditTransactionActivity;
import com.example.expensemanager.ui.transaction.TransactionAdapter;
import com.example.expensemanager.ui.transaction.TransactionViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final String KEY_SCREEN = "current_screen";
    /** A {@link Screen} name to open on launch. */
    public static final String EXTRA_SCREEN = "screen";
    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNavigation;
    private FrameLayout screenContainer;
    private Screen currentScreen = Screen.DASHBOARD;
    private OnBackPressedCallback backCallback;
    private TransactionViewModel transactionViewModel;
    private TagViewModel tagViewModel;
    private TransactionAdapter transactionAdapter;
    private List<TagEntity> tags = Collections.emptyList();
    private BudgetScreen budgetScreen;
    private DashboardScreen dashboardScreen;
    private ReportScreen reportScreen;
    private SettingsScreen settingsScreen;
    private DebtScreen debtScreen;
    private ReminderScreen reminderScreen;
    private SharedBudgetScreen sharedBudgetScreen;
    private GroupScreen groupScreen;
    private ChatScreen chatScreen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            // The root owns insets so Material views do not apply them a second time.
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(findViewById(R.id.main));

        toolbar = findViewById(R.id.toolbar);
        bottomNavigation = findViewById(R.id.bottom_navigation);
        screenContainer = findViewById(R.id.screen_container);
        backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                showScreen(currentScreen.isChild() ? Screen.MORE : Screen.DASHBOARD);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backCallback);

        budgetScreen = new BudgetScreen(this);
        dashboardScreen = new DashboardScreen(this, this::showScreen);
        reportScreen = new ReportScreen(this);
        settingsScreen = new SettingsScreen(this);
        debtScreen = new DebtScreen(this);
        reminderScreen = new ReminderScreen(this);
        sharedBudgetScreen = new SharedBudgetScreen(this);
        groupScreen = new GroupScreen(this);
        chatScreen = new ChatScreen(this);
        transactionViewModel = new ViewModelProvider(this).get(TransactionViewModel.class);
        tagViewModel = new ViewModelProvider(this).get(TagViewModel.class);
        transactionAdapter = new TransactionAdapter(tagViewModel::detachTagFromTransaction);
        // Observed for the whole activity so the list is ready whenever its tab is shown.
        transactionViewModel.getDisplayedTransactions().observe(this, transactionAdapter::submitList);
        tagViewModel.getAllTags().observe(this, list -> {
            tags = list;
            if (currentScreen == Screen.TRANSACTION) {
                renderTagFilter();
            }
        });

        bottomNavigation.setOnItemSelectedListener(item -> {
            showScreen(Screen.fromMenuId(item.getItemId()));
            return true;
        });
        bottomNavigation.setOnItemReselectedListener(item -> {
            // Keep the current view; reselecting a tab must not recreate a screen.
        });
        toolbar.setNavigationOnClickListener(view -> showScreen(Screen.MORE));

        // A notification can ask for a tab; after rotation the saved tab wins.
        Screen restoredScreen = Screen.fromSavedName(savedInstanceState != null
                ? savedInstanceState.getString(KEY_SCREEN) : getIntent().getStringExtra(EXTRA_SCREEN));
        showScreen(restoredScreen);
    }

    private void showScreen(Screen screen) {
        if (currentScreen == screen && screenContainer.getChildCount() > 0) {
            return;
        }
        currentScreen = screen;
        toolbar.setTitle(screen.titleRes);
        if (screen.isChild()) {
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        } else {
            toolbar.setNavigationIcon(null);
        }
        toolbar.setNavigationContentDescription(R.string.navigate_back);
        bottomNavigation.setVisibility(screen.isChild() ? View.GONE : View.VISIBLE);
        bottomNavigation.getMenu().findItem(screen.menuId).setChecked(true);
        // At the overview the disabled callback leaves Android's default exit behavior intact.
        backCallback.setEnabled(screen != Screen.DASHBOARD);

        RecyclerView oldList = screenContainer.findViewById(R.id.rvTransactions);
        if (oldList != null) {
            oldList.setAdapter(null); // the shared adapter must not keep the removed list alive
        }
        budgetScreen.unbind();
        dashboardScreen.unbind();
        reportScreen.unbind();
        debtScreen.unbind();
        reminderScreen.unbind();
        sharedBudgetScreen.unbind();
        groupScreen.unbind();
        chatScreen.unbind();
        settingsScreen.unbind();
        screenContainer.removeAllViews();
        if (screen == Screen.DASHBOARD) {
            dashboardScreen.bind(getLayoutInflater().inflate(R.layout.screen_dashboard, screenContainer, true));
        } else if (screen == Screen.BUDGET) {
            budgetScreen.bind(getLayoutInflater().inflate(R.layout.screen_budget, screenContainer, true));
        } else if (screen == Screen.REPORT) {
            reportScreen.bind(getLayoutInflater().inflate(R.layout.screen_report, screenContainer, true));
        } else if (screen == Screen.SETTINGS) {
            settingsScreen.bind(getLayoutInflater().inflate(R.layout.screen_settings, screenContainer, true));
        } else if (screen == Screen.DEBT) {
            debtScreen.bind(getLayoutInflater().inflate(R.layout.screen_debt, screenContainer, true));
        } else if (screen == Screen.REMINDER) {
            reminderScreen.bind(getLayoutInflater().inflate(R.layout.screen_reminder, screenContainer, true));
        } else if (screen == Screen.SHARED_BUDGET) {
            sharedBudgetScreen.bind(getLayoutInflater().inflate(R.layout.screen_shared_budget, screenContainer, true));
        } else if (screen == Screen.GROUP) {
            groupScreen.bind(getLayoutInflater().inflate(R.layout.screen_group, screenContainer, true));
        } else if (screen == Screen.CHAT) {
            chatScreen.bind(getLayoutInflater().inflate(R.layout.screen_chat, screenContainer, true));
        } else if (screen == Screen.TRANSACTION) {
            getLayoutInflater().inflate(R.layout.screen_transactions, screenContainer, true);
            RecyclerView list = findViewById(R.id.rvTransactions);
            list.setLayoutManager(new LinearLayoutManager(this));
            list.setAdapter(transactionAdapter);
            findViewById(R.id.fabAddTransaction).setOnClickListener(view ->
                    startActivity(new Intent(this, AddEditTransactionActivity.class)));
            renderTagFilter();
        } else if (screen == Screen.MORE) {
            getLayoutInflater().inflate(R.layout.screen_more, screenContainer, true);
            findViewById(R.id.more_categories).setOnClickListener(view ->
                    startActivity(new Intent(this, CategoryActivity.class)));
            bindMoreItem(R.id.more_debt, Screen.DEBT);
            bindMoreItem(R.id.more_reminder, Screen.REMINDER);
            bindMoreItem(R.id.more_shared_budget, Screen.SHARED_BUDGET);
            bindMoreItem(R.id.more_chat, Screen.CHAT);
            bindMoreItem(R.id.more_group, Screen.GROUP);
            bindMoreItem(R.id.more_settings, Screen.SETTINGS);
        } else {
            getLayoutInflater().inflate(R.layout.screen_placeholder, screenContainer, true);
            ((ImageView) findViewById(R.id.screen_icon)).setImageResource(screen.iconRes);
            ((TextView) findViewById(R.id.screen_heading)).setText(screen.headingRes);
            ((TextView) findViewById(R.id.screen_description)).setText(screen.descriptionRes);
            UiStateView stateView = findViewById(R.id.screen_state);
            stateView.showEmpty(getString(screen.emptyTitleRes), getString(screen.emptyMessageRes));
        }
    }

    private void renderTagFilter() {
        ChipGroup group = findViewById(R.id.chipGroupFilterTags);
        group.removeAllViews();
        String selected = transactionViewModel.getTagFilter();
        boolean selectedExists = false;
        for (TagEntity tag : tags) {
            selectedExists |= tag.id.equals(selected);
        }
        if (selected != null && !selectedExists) {
            // The filtered tag was deleted: fall back to every transaction.
            selected = null;
            transactionViewModel.filterByTag(null);
        }
        group.addView(filterChip("Tất cả", null, selected == null));
        for (TagEntity tag : tags) {
            group.addView(filterChip("#" + tag.name, tag.id, tag.id.equals(selected)));
        }
    }

    private Chip filterChip(String text, @Nullable String tagId, boolean checked) {
        Chip chip = new Chip(this);
        chip.setText(text);
        chip.setCheckable(true);
        chip.setChecked(checked);
        chip.setOnClickListener(view -> transactionViewModel.filterByTag(tagId));
        return chip;
    }

    private void bindMoreItem(int viewId, Screen screen) {
        findViewById(viewId).setOnClickListener(view -> showScreen(screen));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString(KEY_SCREEN, currentScreen.name());
        super.onSaveInstanceState(outState);
    }
}
