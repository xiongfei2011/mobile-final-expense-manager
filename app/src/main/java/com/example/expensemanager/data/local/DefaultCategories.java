package com.example.expensemanager.data.local;

import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.R;
import android.content.Context;
import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;

import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.expensemanager.data.model.TransactionType;

public final class DefaultCategories {
    public static final String OTHER_EXPENSE = "sys_other_expense";
    public static final String OTHER_INCOME = "sys_other_income";
    public static final String INTEREST_EXPENSE = "sys_interest_expense";
    public static final String INTEREST_INCOME = "sys_interest_income";
    public static final String GROUP_CONTRIBUTE = "sys_group_contribute";
    public static final String GROUP_REFUND = "sys_group_refund";

    static final String[][] ALL = {
            {"sys_food", "Ăn uống", TransactionType.EXPENSE, "ic_category_food", "#F97316"},
            {"sys_transport", "Đi lại", TransactionType.EXPENSE, "ic_category_transport", "#3B82F6"},
            {"sys_bills", "Hóa đơn", TransactionType.EXPENSE, "ic_category_bills", "#EAB308"},
            {"sys_shopping", "Mua sắm", TransactionType.EXPENSE, "ic_category_shopping", "#EC4899"},
            {"sys_education", "Giáo dục", TransactionType.EXPENSE, "ic_category_education", "#6366F1"},
            {"sys_entertainment", "Giải trí", TransactionType.EXPENSE, "ic_category_entertainment", "#A855F7"},
            {"sys_health", "Sức khỏe", TransactionType.EXPENSE, "ic_category_health", "#EF4444"},
            {INTEREST_EXPENSE, "Lãi vay", TransactionType.EXPENSE, "ic_category_interest", "#64748B"},
            {GROUP_CONTRIBUTE, "Góp quỹ nhóm", TransactionType.EXPENSE, "ic_category_group", "#0EA5E9"},
            {OTHER_EXPENSE, "Khác", TransactionType.EXPENSE, "ic_category_other", "#94A3B8"},
            {"sys_salary", "Lương", TransactionType.INCOME, "ic_category_salary", "#10B981"},
            {"sys_bonus", "Thưởng", TransactionType.INCOME, "ic_category_bonus", "#14B8A6"},
            {INTEREST_INCOME, "Lãi cho vay", TransactionType.INCOME, "ic_category_interest", "#22C55E"},
            {GROUP_REFUND, "Hoàn quỹ nhóm", TransactionType.INCOME, "ic_category_group", "#0EA5E9"},
            {OTHER_INCOME, "Khác", TransactionType.INCOME, "ic_category_other", "#94A3B8"},
    };

    /** Display names, in the order of {@link #ALL}; the rows above are the Vietnamese seed. */
    private static final int[] NAMES = {
            R.string.category_name_food,
            R.string.category_name_transport,
            R.string.category_name_bills,
            R.string.category_name_shopping,
            R.string.category_name_education,
            R.string.category_name_entertainment,
            R.string.category_name_health,
            R.string.category_name_interest_expense,
            R.string.category_name_group_contribute,
            R.string.category_name_other_expense,
            R.string.category_name_salary,
            R.string.category_name_bonus,
            R.string.category_name_interest_income,
            R.string.category_name_group_refund,
            R.string.category_name_other_income
    };

    private DefaultCategories() {
    }

    /**
     * Renames the default categories into the app's language, in the background. Every screen,
     * report and export reads the name from the database, so this one place covers them all.
     */
    public static void applyLanguage(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        AppExecutors.getInstance().io().execute(() -> {
            for (int i = 0; i < ALL.length; i++) {
                db.categoryDao().renameDefault(ALL[i][0], context.getString(NAMES[i]));
            }
        });
    }

    public static String otherFor(String type) {
        return TransactionType.INCOME.equals(type) ? OTHER_INCOME : OTHER_EXPENSE;
    }

    /** Inserts every default category; existing ids are left untouched. */
    static void insertAll(SupportSQLiteDatabase db, long now) {
        for (String[] row : ALL) {
            ContentValues values = new ContentValues();
            values.putNull("userId");
            values.put("id", row[0]);
            values.put("name", row[1]);
            values.put("type", row[2]);
            values.put("icon", row[3]);
            values.put("color", row[4]);
            values.put("createdAt", now);
            values.put("updatedAt", now);
            values.put("isDeleted", 0);
            db.insert("categories", SQLiteDatabase.CONFLICT_IGNORE, values);
        }
    }
}
