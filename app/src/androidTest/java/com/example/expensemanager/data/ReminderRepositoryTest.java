package com.example.expensemanager.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.DefaultCategories;
import com.example.expensemanager.data.model.CategoryEntity;
import com.example.expensemanager.data.model.ReminderEntity;
import com.example.expensemanager.data.model.ReminderWithCategory;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.repository.CategoryRepository;
import com.example.expensemanager.data.repository.ReminderRepository;
import com.example.expensemanager.util.AppExecutors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.Instant;
import java.util.List;

/** Payment reminders follow docs/data-model.md 3.9, 4.2, 6.3 and 7.1. */
@RunWith(AndroidJUnit4.class)
public class ReminderRepositoryTest {
    private static final long NOV_28 = Instant.parse("2026-11-28T05:00:00Z").toEpochMilli();

    private AppDatabase db;
    private ReminderRepository reminders;
    private CategoryRepository categories;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = AppDatabase.configure(Room.inMemoryDatabaseBuilder(context, AppDatabase.class)).build();
        AppExecutors direct = new AppExecutors(Runnable::run, Runnable::run);
        reminders = new ReminderRepository(db, direct);
        categories = new CategoryRepository(db, direct);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void payingAMonthlyBillAddsAnExpenseAndMovesToNextMonth() throws Exception {
        ReminderEntity internet = save(reminder("Tiền internet", "sys_bills", ReminderEntity.REPEAT_MONTHLY));

        TestCallback<TransactionEntity> paid = new TestCallback<>();
        reminders.markPaid(internet.id, 250_000, NOV_28, paid);
        TransactionEntity expense = paid.awaitSuccess();

        assertEquals(TransactionType.EXPENSE, expense.type);
        assertEquals("sys_bills", expense.categoryId);
        assertEquals(250_000, db.transactionDao().findById(expense.id).amountVnd);
        assertEquals("Tiền internet", expense.note);
        ReminderEntity next = all().get(0).reminder;
        assertEquals("2026-12-28", next.dueDate);
        assertTrue(next.isActive);
    }

    @Test
    public void aOneOffReminderEndsWhenPaidAndCannotBePaidTwice() throws Exception {
        ReminderEntity once = save(reminder("Học phí", null, ReminderEntity.REPEAT_NONE));
        TestCallback<TransactionEntity> paid = new TestCallback<>();
        reminders.markPaid(once.id, 1_000_000, NOV_28, paid);
        assertEquals("No category means Khác", DefaultCategories.OTHER_EXPENSE, paid.awaitSuccess().categoryId);
        assertFalse(all().get(0).reminder.isActive);

        TestCallback<TransactionEntity> again = new TestCallback<>();
        reminders.markPaid(once.id, 1_000_000, NOV_28, again);
        again.awaitError();
    }

    @Test
    public void wrongRemindersAreRejected() throws Exception {
        ReminderEntity noTitle = reminder(" ", null, ReminderEntity.REPEAT_MONTHLY);
        TestCallback<ReminderEntity> blank = new TestCallback<>();
        reminders.save(noTitle, blank);
        blank.awaitError();

        ReminderEntity income = reminder("Lương", "sys_salary", ReminderEntity.REPEAT_MONTHLY);
        TestCallback<ReminderEntity> incomeCategory = new TestCallback<>();
        reminders.save(income, incomeCategory);
        incomeCategory.awaitError();

        ReminderEntity zero = reminder("Điện", null, ReminderEntity.REPEAT_MONTHLY);
        zero.amount = 0L;
        TestCallback<ReminderEntity> zeroAmount = new TestCallback<>();
        reminders.save(zero, zeroAmount);
        zeroAmount.awaitError();
    }

    @Test
    public void deletingACategoryMovesItsRemindersToOther() throws Exception {
        CategoryEntity rent = new CategoryEntity();
        rent.name = "Tiền nhà";
        rent.type = TransactionType.EXPENSE;
        rent.icon = "ic_category_other";
        rent.color = "#94A3B8";
        TestCallback<CategoryEntity> added = new TestCallback<>();
        categories.add(rent, added);
        rent = added.awaitSuccess();
        save(reminder("Tiền nhà", rent.id, ReminderEntity.REPEAT_MONTHLY));

        TestCallback<Void> deleted = new TestCallback<>();
        categories.delete(rent.id, deleted);
        deleted.awaitSuccess();
        assertEquals(DefaultCategories.OTHER_EXPENSE, all().get(0).reminder.categoryId);

        TestCallback<Void> gone = new TestCallback<>();
        reminders.delete(all().get(0).reminder.id, gone);
        gone.awaitSuccess();
        assertTrue(all().isEmpty());
    }

    private ReminderEntity save(ReminderEntity reminder) throws InterruptedException {
        TestCallback<ReminderEntity> callback = new TestCallback<>();
        reminders.save(reminder, callback);
        return callback.awaitSuccess();
    }

    private List<ReminderWithCategory> all() throws InterruptedException {
        TestCallback<List<ReminderWithCategory>> callback = new TestCallback<>();
        reminders.getAll(callback);
        return callback.awaitSuccess();
    }

    private static ReminderEntity reminder(String title, String categoryId, String repeat) {
        ReminderEntity reminder = new ReminderEntity();
        reminder.title = title;
        reminder.type = ReminderEntity.BILL;
        reminder.categoryId = categoryId;
        reminder.dueDate = "2026-11-28";
        reminder.repeat = repeat;
        assertNull(reminder.debtId);
        return reminder;
    }
}
