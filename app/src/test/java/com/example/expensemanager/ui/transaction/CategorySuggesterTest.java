package com.example.expensemanager.ui.transaction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.TransactionType;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class CategorySuggesterTest {
    private static final List<CategoryEntity> CATEGORIES = Arrays.asList(
            category("sys_food", "Ăn uống", TransactionType.EXPENSE, null),
            category("sys_transport", "Đi lại", TransactionType.EXPENSE, null),
            category("sys_bills", "Hóa đơn", TransactionType.EXPENSE, null),
            category("sys_shopping", "Mua sắm", TransactionType.EXPENSE, null),
            category("sys_education", "Giáo dục", TransactionType.EXPENSE, null),
            category("sys_entertainment", "Giải trí", TransactionType.EXPENSE, null),
            category("sys_health", "Sức khỏe", TransactionType.EXPENSE, null),
            category("sys_other_expense", "Khác", TransactionType.EXPENSE, null),
            category("custom_pets", "Thú cưng", TransactionType.EXPENSE, LocalUser.ID),
            category("sys_salary", "Lương", TransactionType.INCOME, null),
            category("sys_bonus", "Thưởng", TransactionType.INCOME, null),
            category("sys_other_income", "Khác", TransactionType.INCOME, null)
    );

    @Test
    public void clearKeywordMatchesAccentedAndUnaccented() {
        assertEquals("sys_food", CategorySuggester.suggest("Ăn trưa cơm tấm", TransactionType.EXPENSE, CATEGORIES).id);
        assertEquals("sys_food", CategorySuggester.suggest("ca phe sua da", TransactionType.EXPENSE, CATEGORIES).id);
        assertEquals("sys_transport", CategorySuggester.suggest("Đổ xăng Grab", TransactionType.EXPENSE, CATEGORIES).id);
        assertEquals("sys_bills", CategorySuggester.suggest("Tiền điện tháng 11", TransactionType.EXPENSE, CATEGORIES).id);
        assertEquals("sys_education", CategorySuggester.suggest("Đóng học phí IELTS", TransactionType.EXPENSE, CATEGORIES).id);
        assertEquals("sys_entertainment", CategorySuggester.suggest("Xem phim CGV", TransactionType.EXPENSE, CATEGORIES).id);
        assertEquals("sys_health", CategorySuggester.suggest("Mua thuốc Pharmacity", TransactionType.EXPENSE, CATEGORIES).id);
    }

    @Test
    public void suggestionRespectsTransactionType() {
        assertNull(CategorySuggester.suggest("Nhận lương tháng 11", TransactionType.EXPENSE, CATEGORIES));
        CategoryEntity salary = CategorySuggester.suggest("Nhận lương tháng 11", TransactionType.INCOME, CATEGORIES);
        assertNotNull(salary);
        assertEquals("sys_salary", salary.id);

        assertNull(CategorySuggester.suggest("Ăn trưa", TransactionType.INCOME, CATEGORIES));
        assertEquals("sys_bonus", CategorySuggester.suggest("Thưởng dự án KPI", TransactionType.INCOME, CATEGORIES).id);
    }

    @Test
    public void multipleKeywordsAndWholeWordBoundaries() {
        // Multi-word "nuoc ngot" (score 2) beats single-word "nuoc" in bills (score 1).
        assertEquals("sys_food", CategorySuggester.suggest("Mua nước ngọt", TransactionType.EXPENSE, CATEGORIES).id);
        // "do xang" (score 2) beats single-word "sach" (score 1).
        assertEquals("sys_transport", CategorySuggester.suggest("Đổ xăng rồi mua sách", TransactionType.EXPENSE, CATEGORIES).id);
        // "xet nghiem" must not falsely match "xe" in transport; matches health.
        assertEquals("sys_health", CategorySuggester.suggest("Xét nghiệm tổng quát", TransactionType.EXPENSE, CATEGORIES).id);
    }

    @Test
    public void customCategoryNameMatchesAndUnknownReturnsNull() {
        assertEquals("custom_pets", CategorySuggester.suggest("Mua đồ ăn thú cưng", TransactionType.EXPENSE, CATEGORIES).id);
        assertNull(CategorySuggester.suggest("Chi lặt vặt abc", TransactionType.EXPENSE, CATEGORIES));
        assertNull(CategorySuggester.suggest("   ", TransactionType.EXPENSE, CATEGORIES));
        assertNull(CategorySuggester.suggest(null, TransactionType.EXPENSE, CATEGORIES));
    }

    private static CategoryEntity category(String id, String name, String type, String userId) {
        CategoryEntity entity = new CategoryEntity();
        entity.id = id;
        entity.name = name;
        entity.type = type;
        entity.userId = userId;
        return entity;
    }
}
