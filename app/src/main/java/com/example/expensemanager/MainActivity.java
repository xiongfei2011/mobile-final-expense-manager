package com.example.expensemanager;

import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.ui.navigation.Screen;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
    private static final String KEY_SCREEN = "current_screen";
    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNavigation;
    private FrameLayout screenContainer;
    private Screen currentScreen = Screen.DASHBOARD;
    private OnBackPressedCallback backCallback;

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
        bottomNavigation.setOnItemSelectedListener(item -> {
            showScreen(Screen.fromMenuId(item.getItemId()));
            return true;
        });
        bottomNavigation.setOnItemReselectedListener(item -> {
            // Keep the current view; reselecting a tab must not recreate a screen.
        });
        toolbar.setNavigationOnClickListener(view -> showScreen(Screen.MORE));

        Screen restoredScreen = Screen.DASHBOARD;
        if (savedInstanceState != null) {
            restoredScreen = Screen.fromSavedName(savedInstanceState.getString(KEY_SCREEN));
        }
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

        screenContainer.removeAllViews();
        if (screen == Screen.MORE) {
            getLayoutInflater().inflate(R.layout.screen_more, screenContainer, true);
            bindMoreItem(R.id.more_debt, Screen.DEBT);
            bindMoreItem(R.id.more_reminder, Screen.REMINDER);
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

    private void bindMoreItem(int viewId, Screen screen) {
        findViewById(viewId).setOnClickListener(view -> showScreen(screen));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString(KEY_SCREEN, currentScreen.name());
        super.onSaveInstanceState(outState);
    }
}
