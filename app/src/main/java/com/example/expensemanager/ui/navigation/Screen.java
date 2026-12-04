package com.example.expensemanager.ui.navigation;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.StringRes;

import com.example.expensemanager.R;

public enum Screen {
    DASHBOARD(R.id.navigation_dashboard, R.string.title_dashboard, R.drawable.ic_dashboard,
            R.string.heading_dashboard, R.string.description_dashboard,
            R.string.empty_dashboard_title, R.string.empty_dashboard_message),
    TRANSACTION(R.id.navigation_transaction, R.string.title_transaction, R.drawable.ic_transaction,
            R.string.heading_transaction, R.string.description_transaction,
            R.string.empty_transaction_title, R.string.empty_transaction_message),
    BUDGET(R.id.navigation_budget, R.string.title_budget, R.drawable.ic_budget,
            R.string.heading_budget, R.string.description_budget,
            R.string.empty_budget_title, R.string.empty_budget_message),
    REPORT(R.id.navigation_report, R.string.title_report, R.drawable.ic_report,
            R.string.heading_report, R.string.description_report,
            R.string.empty_report_title, R.string.empty_report_message),
    MORE(R.id.navigation_more, R.string.title_more, R.drawable.ic_more,
            R.string.heading_more, R.string.description_more,
            R.string.state_empty_title, R.string.state_empty_message),
    DEBT(R.id.navigation_more, R.string.title_debt, R.drawable.ic_debt,
            R.string.heading_debt, R.string.description_debt,
            R.string.empty_debt_title, R.string.empty_debt_message),
    REMINDER(R.id.navigation_more, R.string.title_reminder, R.drawable.ic_reminder,
            R.string.heading_reminder, R.string.description_reminder,
            R.string.empty_reminder_title, R.string.empty_reminder_message),
    SHARED_BUDGET(R.id.navigation_more, R.string.title_shared_budget, R.drawable.ic_budget,
            R.string.heading_shared_budget, R.string.description_shared_budget,
            R.string.empty_shared_budget_title, R.string.empty_shared_budget_message),
    CHAT(R.id.navigation_more, R.string.title_chat, R.drawable.ic_chat,
            R.string.heading_chat, R.string.description_chat,
            R.string.empty_chat_title, R.string.empty_chat_message),
    GROUP(R.id.navigation_more, R.string.title_group, R.drawable.ic_group,
            R.string.heading_group, R.string.description_group,
            R.string.empty_group_title, R.string.empty_group_message),
    SETTINGS(R.id.navigation_more, R.string.title_settings, R.drawable.ic_settings,
            R.string.heading_settings, R.string.description_settings,
            R.string.empty_settings_title, R.string.empty_settings_message);

    @IdRes public final int menuId;
    @StringRes public final int titleRes;
    @DrawableRes public final int iconRes;
    @StringRes public final int headingRes;
    @StringRes public final int descriptionRes;
    @StringRes public final int emptyTitleRes;
    @StringRes public final int emptyMessageRes;

    Screen(int menuId, int titleRes, int iconRes, int headingRes, int descriptionRes,
           int emptyTitleRes, int emptyMessageRes) {
        this.menuId = menuId;
        this.titleRes = titleRes;
        this.iconRes = iconRes;
        this.headingRes = headingRes;
        this.descriptionRes = descriptionRes;
        this.emptyTitleRes = emptyTitleRes;
        this.emptyMessageRes = emptyMessageRes;
    }

    public boolean isChild() {
        return menuId == R.id.navigation_more && this != MORE;
    }

    public static Screen fromMenuId(int menuId) {
        for (Screen screen : values()) {
            if (!screen.isChild() && screen.menuId == menuId) {
                return screen;
            }
        }
        return DASHBOARD;
    }

    public static Screen fromSavedName(String name) {
        if (name != null) {
            try {
                return valueOf(name);
            } catch (IllegalArgumentException ignored) {
                // A removed or renamed route safely falls back to the overview.
            }
        }
        return DASHBOARD;
    }
}
