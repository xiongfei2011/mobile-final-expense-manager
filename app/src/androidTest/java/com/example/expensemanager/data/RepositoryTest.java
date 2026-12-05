package com.example.expensemanager.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.expensemanager.R;
import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.DefaultCategories;
import com.example.expensemanager.data.model.BudgetEntity;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.TagEntity;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.model.TransactionWithDetails;
import com.example.expensemanager.data.repository.BudgetRepository;
import com.example.expensemanager.data.repository.CategoryRepository;
import com.example.expensemanager.data.repository.TagRepository;
import com.example.expensemanager.data.repository.TransactionRepository;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.DateRanges;
import com.example.expensemanager.util.MoneyUtils;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Add, read, update and delete through the repositories, with the rules from docs/data-model.md. */
@RunWith(AndroidJUnit4.class)
public class RepositoryTest {
    private static final YearMonth NOVEMBER = YearMonth.of(2026, 11);
    private static final long NOV_3 = Instant.parse("2026-11-03T05:00:00Z").toEpochMilli();
    private static final long OCT_31_NIGHT = Instant.parse("2026-10-31T16:59:59Z").toEpochMilli();

    private AppDatabase db;
    private CategoryRepository categories;
    private TransactionRepository transactions;
    private BudgetRepository budgets;
    private TagRepository tags;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = AppDatabase.configure(Room.inMemoryDatabaseBuilder(context, AppDatabase.class)).build();
        // Run work and callbacks on the test thread so each call finishes before the next line.
        AppExecutors direct = new AppExecutors(Runnable::run, Runnable::run);
        categories = new CategoryRepository(db, direct);
        transactions = new TransactionRepository(db, direct);
        budgets = new BudgetRepository(db, direct);
        tags = new TagRepository(db, direct);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void defaultCategoriesAreCreatedWithTheDatabase() {
        List<CategoryEntity> expense = db.categoryDao().getByType(LocalUser.ID, TransactionType.EXPENSE);
        List<CategoryEntity> income = db.categoryDao().getByType(LocalUser.ID, TransactionType.INCOME);
        assertEquals(10, expense.size());
        assertEquals(5, income.size());
        assertNotNull(db.categoryDao().findById("sys_food"));
        assertNotNull(db.categoryDao().findById(DefaultCategories.OTHER_EXPENSE));
    }

    @Test
    public void transactionAddReadUpdateDelete() throws Exception {
        TestCallback<TransactionEntity> added = new TestCallback<>();
        transactions.add(transaction(TransactionType.EXPENSE, "sys_food", 120_000, NOV_3), added);
        TransactionEntity saved = added.awaitSuccess();
        assertFalse(saved.id.isEmpty());
        assertEquals(120_000, saved.amountVnd);
        assertEquals(1, visibleInNovember().size());

        saved.amount = 150_000;
        saved.note = "Ăn trưa";
        TestCallback<TransactionEntity> updated = new TestCallback<>();
        transactions.update(saved, updated);
        updated.awaitSuccess();
        TransactionEntity reloaded = db.transactionDao().findById(saved.id);
        assertEquals(150_000, reloaded.amountVnd);
        assertEquals("Ăn trưa", reloaded.note);

        TestCallback<Void> deleted = new TestCallback<>();
        transactions.delete(saved.id, deleted);
        deleted.awaitSuccess();
        assertTrue(visibleInNovember().isEmpty());
        assertTrue("Soft delete keeps the row", db.transactionDao().findById(saved.id).isDeleted);
        assertEquals(0, total(TransactionType.EXPENSE));
    }

    @Test
    public void monthTotalsCountHiddenButListsDoNot() throws Exception {
        add(transaction(TransactionType.INCOME, "sys_salary", 15_000_000, NOV_3));
        TransactionEntity hidden = transaction(TransactionType.EXPENSE, "sys_health", 300_000, NOV_3);
        hidden.isHidden = true;
        add(hidden);
        // One second before November in Vietnam time: belongs to October.
        add(transaction(TransactionType.EXPENSE, "sys_food", 50_000, OCT_31_NIGHT));

        assertEquals(15_000_000, total(TransactionType.INCOME));
        assertEquals(300_000, total(TransactionType.EXPENSE));
        assertEquals(1, visibleInNovember().size());
    }

    @Test
    public void hidingKeepsTheTransactionInTotalsAndTheShowHiddenList() throws Exception {
        TransactionEntity saved = add(transaction(TransactionType.EXPENSE, "sys_health", 300_000, NOV_3));
        long before = saved.updatedAt;

        TestCallback<Void> hid = new TestCallback<>();
        transactions.setHidden(saved.id, true, hid);
        hid.awaitSuccess();
        assertTrue(firstValue(transactions.observeWithDetails(null)).isEmpty());
        assertEquals(1, firstValue(transactions.observeAllWithDetails()).size());
        assertEquals(300_000, total(TransactionType.EXPENSE));
        TransactionEntity stored = db.transactionDao().findById(saved.id);
        assertTrue(stored.isHidden);
        assertTrue("The change syncs", stored.updatedAt >= before);

        TestCallback<Void> shown = new TestCallback<>();
        transactions.setHidden(saved.id, false, shown);
        shown.awaitSuccess();
        assertEquals(1, firstValue(transactions.observeWithDetails(null)).size());
    }

    @Test
    public void invalidTransactionsAreRejected() throws Exception {
        TestCallback<TransactionEntity> zero = new TestCallback<>();
        transactions.add(transaction(TransactionType.EXPENSE, "sys_food", 0, NOV_3), zero);
        zero.awaitError();

        TestCallback<TransactionEntity> wrongType = new TestCallback<>();
        transactions.add(transaction(TransactionType.INCOME, "sys_food", 1_000, NOV_3), wrongType);
        assertEquals(ApplicationProvider.getApplicationContext().getString(R.string.err_category_wrong_type), wrongType.awaitError().getMessage());

        TransactionEntity usd = transaction(TransactionType.EXPENSE, "sys_education", 2_000, NOV_3);
        usd.currency = "USD";
        TestCallback<TransactionEntity> notConverted = new TestCallback<>();
        transactions.add(usd, notConverted);
        notConverted.awaitError();

        assertTrue(visibleInNovember().isEmpty());
    }

    @Test
    public void foreignCurrencyTransactionKeepsOriginalAmountAndConvertedVnd() throws Exception {
        TransactionEntity usd = transaction(TransactionType.EXPENSE, "sys_education", 2_000, NOV_3);
        usd.currency = "USD";
        usd.amountVnd = MoneyUtils.toVnd(usd.amount, usd.currency, "25400");
        TransactionEntity saved = add(usd);

        TransactionEntity reloaded = db.transactionDao().findById(saved.id);
        assertNotNull(reloaded);
        assertEquals("USD", reloaded.currency);
        assertEquals(2_000, reloaded.amount);
        assertEquals(508_000, reloaded.amountVnd);
        assertEquals(508_000, total(TransactionType.EXPENSE));
    }

    @Test
    public void categoryAddRenameAndDuplicateName() throws Exception {
        CategoryEntity pets = addCategory("Nuôi mèo");
        assertEquals(LocalUser.ID, pets.userId);

        TestCallback<CategoryEntity> duplicate = new TestCallback<>();
        categories.add(category("  NUÔI MÈO "), duplicate);
        duplicate.awaitError();

        TestCallback<CategoryEntity> sameAsDefault = new TestCallback<>();
        categories.add(category("ăn uống"), sameAsDefault);
        sameAsDefault.awaitError();

        pets.name = "Thú cưng";
        TestCallback<CategoryEntity> renamed = new TestCallback<>();
        categories.update(pets, renamed);
        renamed.awaitSuccess();
        assertEquals("Thú cưng", db.categoryDao().findById(pets.id).name);
    }

    @Test
    public void emptyCategoryAndTagNamesAreRejected() throws Exception {
        TestCallback<CategoryEntity> emptyCategory = new TestCallback<>();
        categories.add(category("   "), emptyCategory);
        assertEquals(ApplicationProvider.getApplicationContext().getString(R.string.err_category_name_length), emptyCategory.awaitError().getMessage());

        CategoryEntity pets = addCategory("Nuôi mèo");
        pets.name = "";
        TestCallback<CategoryEntity> renamedEmpty = new TestCallback<>();
        categories.update(pets, renamedEmpty);
        renamedEmpty.awaitError();
        assertEquals("Nuôi mèo", db.categoryDao().findById(pets.id).name);

        TestCallback<TagEntity> emptyTag = new TestCallback<>();
        tags.add("   ", emptyTag);
        assertEquals(ApplicationProvider.getApplicationContext().getString(R.string.err_tag_name_length), emptyTag.awaitError().getMessage());
    }

    @Test
    public void categoryNameOnlyHasToBeUniqueWithinItsType() throws Exception {
        // "Lương" is a default income category; an expense category may use the same name.
        CategoryEntity expenseSalary = addCategory("Lương");
        assertEquals(TransactionType.EXPENSE, expenseSalary.type);
    }

    @Test
    public void defaultCategoryCannotBeChanged() throws Exception {
        TestCallback<Void> delete = new TestCallback<>();
        categories.delete("sys_food", delete);
        delete.awaitError();

        CategoryEntity food = db.categoryDao().findById("sys_food");
        food.name = "Đồ ăn";
        TestCallback<CategoryEntity> rename = new TestCallback<>();
        categories.update(food, rename);
        rename.awaitError();
        assertEquals("Ăn uống", db.categoryDao().findById("sys_food").name);
    }

    @Test
    public void deletingCategoryInUseMovesTransactionsAndDeletesBudgets() throws Exception {
        CategoryEntity pets = addCategory("Nuôi mèo");
        TransactionEntity food = add(transaction(TransactionType.EXPENSE, pets.id, 200_000, NOV_3));
        BudgetEntity budget = addBudget(pets.id, 500_000);

        TestCallback<Void> deleted = new TestCallback<>();
        categories.delete(pets.id, deleted);
        deleted.awaitSuccess();

        assertTrue(db.categoryDao().findById(pets.id).isDeleted);
        assertEquals(DefaultCategories.OTHER_EXPENSE, db.transactionDao().findById(food.id).categoryId);
        assertTrue(db.budgetDao().findById(budget.id).isDeleted);
        assertEquals(200_000, total(TransactionType.EXPENSE));
    }

    @Test
    public void budgetAddUpdateDeleteAndOnePerCategoryAndMonth() throws Exception {
        BudgetEntity food = addBudget("sys_food", 2_000_000);
        assertEquals(1, db.budgetDao().getPersonalByMonth(LocalUser.ID, "2026-11").size());

        TestCallback<BudgetEntity> duplicate = new TestCallback<>();
        budgets.add(budget("sys_food", 1_000_000), duplicate);
        duplicate.awaitError();

        TestCallback<BudgetEntity> incomeCategory = new TestCallback<>();
        budgets.add(budget("sys_salary", 1_000_000), incomeCategory);
        incomeCategory.awaitError();

        food.limitAmount = 2_500_000;
        TestCallback<BudgetEntity> updated = new TestCallback<>();
        budgets.update(food, updated);
        updated.awaitSuccess();
        assertEquals(2_500_000, db.budgetDao().findById(food.id).limitAmount);

        TestCallback<Void> deleted = new TestCallback<>();
        budgets.delete(food.id, deleted);
        deleted.awaitSuccess();
        assertTrue(db.budgetDao().getPersonalByMonth(LocalUser.ID, "2026-11").isEmpty());

        // After the old budget is deleted, the same category can get a new one.
        addBudget("sys_food", 1_000_000);
    }

    @Test
    public void budgetProgressCountsOnlyExpensesOfItsMonthAndCategory() throws Exception {
        addBudget("sys_food", 1_000_000);
        addBudget(null, 3_000_000);
        add(transaction(TransactionType.EXPENSE, "sys_food", 700_000, NOV_3));
        add(transaction(TransactionType.EXPENSE, "sys_health", 300_000, NOV_3));
        add(transaction(TransactionType.EXPENSE, "sys_food", 999_000, OCT_31_NIGHT)); // still October
        add(transaction(TransactionType.INCOME, "sys_salary", 5_000_000, NOV_3));

        DateRanges.Range range = DateRanges.month(NOVEMBER);
        List<BudgetProgress> progress = db.budgetDao().getProgress(
                LocalUser.ID, NOVEMBER.toString(), range.from, range.to);
        assertEquals(2, progress.size());
        assertNull("The whole-month budget comes first", progress.get(0).budget.categoryId);
        assertEquals(1_000_000, progress.get(0).spent);
        assertEquals(700_000, progress.get(1).spent);
        assertNotNull(progress.get(1).categoryName);

        // Food goes 700k → 850k of 1M (passes 80%); the month goes 1M → 1.15M of 3M (no alert).
        TestCallback<List<BudgetProgress>> crossed = new TestCallback<>();
        budgets.findCrossedBy(add(transaction(TransactionType.EXPENSE, "sys_food", 150_000, NOV_3)), crossed);
        List<BudgetProgress> alerts = crossed.awaitSuccess();
        assertEquals(1, alerts.size());
        assertEquals("sys_food", alerts.get(0).budget.categoryId);
    }

    @Test
    public void tagsAreSavedWithTransactionAndDeletingATagKeepsTheTransaction() throws Exception {
        TestCallback<TagEntity> travelAdded = new TestCallback<>();
        tags.add("Du lịch", travelAdded);
        TagEntity travel = travelAdded.awaitSuccess();

        TestCallback<TagEntity> duplicate = new TestCallback<>();
        tags.add("  DU LỊCH ", duplicate);
        duplicate.awaitError();

        TestCallback<TransactionEntity> added = new TestCallback<>();
        transactions.add(transaction(TransactionType.EXPENSE, "sys_food", 120_000, NOV_3),
                Collections.singletonList(travel.id), added);
        TransactionEntity saved = added.awaitSuccess();
        assertEquals(1, tagLinks(saved.id));

        TestCallback<Void> deleted = new TestCallback<>();
        tags.delete(travel.id, deleted);
        deleted.awaitSuccess();
        assertEquals(0, tagLinks(saved.id));
        assertEquals(1, visibleInNovember().size());

        // The tag check fails after the insert, so this proves the insert is rolled back too.
        TestCallback<TransactionEntity> withDeletedTag = new TestCallback<>();
        transactions.add(transaction(TransactionType.EXPENSE, "sys_food", 50_000, NOV_3),
                Collections.singletonList(travel.id), withDeletedTag);
        withDeletedTag.awaitError();
        assertEquals(1, visibleInNovember().size());
    }

    @Test
    public void transactionWithSeveralTagsCanBeFilteredAndUntagged() throws Exception {
        TagEntity travel = addTag("Du lịch");
        TagEntity work = addTag("Công tác");
        TestCallback<TransactionEntity> added = new TestCallback<>();
        transactions.add(transaction(TransactionType.EXPENSE, "sys_transport", 500_000, NOV_3),
                Arrays.asList(travel.id, work.id), added);
        TransactionEntity trip = added.awaitSuccess();
        TransactionEntity lunch = add(transaction(TransactionType.EXPENSE, "sys_food", 80_000, NOV_3));
        assertEquals(2, tagLinks(trip.id));

        List<TransactionWithDetails> all = firstValue(transactions.observeWithDetails(null));
        assertEquals(2, all.size());
        List<TransactionWithDetails> byTravel = firstValue(transactions.observeWithDetails(travel.id));
        assertEquals(1, byTravel.size());
        assertEquals(trip.id, byTravel.get(0).transaction.id);
        assertEquals(2, byTravel.get(0).tags.size());

        TestCallback<Void> untagged = new TestCallback<>();
        tags.detach(trip.id, work.id, untagged);
        untagged.awaitSuccess();
        assertEquals(1, tagLinks(trip.id));
        assertTrue("Untagging keeps the transaction", firstValue(transactions.observeWithDetails(work.id)).isEmpty());
        assertEquals(1, firstValue(transactions.observeWithDetails(travel.id)).size());
        assertEquals(2, visibleInNovember().size());
        assertNotNull(db.transactionDao().findById(lunch.id));
    }

    private TagEntity addTag(String name) throws InterruptedException {
        TestCallback<TagEntity> callback = new TestCallback<>();
        tags.add(name, callback);
        return callback.awaitSuccess();
    }

    /** The first value a Room LiveData query emits; Room runs the query on its own thread. */
    private static <T> T firstValue(LiveData<T> live) throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<T> value = new AtomicReference<>();
        Observer<T> observer = emitted -> {
            value.set(emitted);
            latch.countDown();
        };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> live.observeForever(observer));
        try {
            assertTrue("LiveData emitted nothing", latch.await(5, TimeUnit.SECONDS));
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> live.removeObserver(observer));
        }
        return value.get();
    }

    private int tagLinks(String transactionId) {
        try (Cursor cursor = db.query("SELECT COUNT(*) FROM transaction_tags WHERE transactionId = ?",
                new Object[]{transactionId})) {
            cursor.moveToFirst();
            return cursor.getInt(0);
        }
    }

    private List<TransactionEntity> visibleInNovember() {
        DateRanges.Range range = DateRanges.month(NOVEMBER);
        return db.transactionDao().getVisibleInRange(LocalUser.ID, range.from, range.to);
    }

    private long total(String type) {
        DateRanges.Range range = DateRanges.month(NOVEMBER);
        return db.transactionDao().getTotal(LocalUser.ID, type, range.from, range.to);
    }

    private TransactionEntity add(TransactionEntity transaction) throws InterruptedException {
        TestCallback<TransactionEntity> callback = new TestCallback<>();
        transactions.add(transaction, callback);
        return callback.awaitSuccess();
    }

    private CategoryEntity addCategory(String name) throws InterruptedException {
        TestCallback<CategoryEntity> callback = new TestCallback<>();
        categories.add(category(name), callback);
        return callback.awaitSuccess();
    }

    private BudgetEntity addBudget(String categoryId, long limit) throws InterruptedException {
        TestCallback<BudgetEntity> callback = new TestCallback<>();
        budgets.add(budget(categoryId, limit), callback);
        return callback.awaitSuccess();
    }

    static TransactionEntity transaction(String type, String categoryId, long amount, long date) {
        TransactionEntity transaction = new TransactionEntity();
        transaction.type = type;
        transaction.categoryId = categoryId;
        transaction.amount = amount;
        transaction.currency = "VND";
        transaction.date = date;
        return transaction;
    }

    private static CategoryEntity category(String name) {
        CategoryEntity category = new CategoryEntity();
        category.name = name;
        category.type = TransactionType.EXPENSE;
        category.icon = "ic_category_other";
        category.color = "#94A3B8";
        return category;
    }

    private static BudgetEntity budget(String categoryId, long limit) {
        BudgetEntity budget = new BudgetEntity();
        budget.categoryId = categoryId;
        budget.limitAmount = limit;
        budget.month = NOVEMBER.toString();
        return budget;
    }
}
