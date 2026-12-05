package com.example.expensemanager.data;

import com.example.expensemanager.util.MoneyUtils;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensemanager.R;
import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.local.DefaultCategories;
import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.model.DebtPaymentEntity;
import com.example.expensemanager.data.model.DebtProgress;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.model.TransactionType;
import com.example.expensemanager.data.repository.DebtRepository;
import com.example.expensemanager.util.AppExecutors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.Instant;
import java.util.List;

/** Debts and payments follow docs/data-model.md 3.7, 3.8 and 7.1. */
@RunWith(AndroidJUnit4.class)
public class DebtRepositoryTest {
    private static final long NOV_25 = Instant.parse("2026-11-25T05:00:00Z").toEpochMilli();

    private AppDatabase db;
    private DebtRepository debts;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = AppDatabase.configure(Room.inMemoryDatabaseBuilder(context, AppDatabase.class)).build();
        debts = new DebtRepository(db, new AppExecutors(Runnable::run, Runnable::run));
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void interestOfABorrowedDebtBecomesAnExpenseButThePrincipalDoesNot() throws Exception {
        DebtEntity debt = save(debt(DebtEntity.BORROW, 5_000_000, "2026-11-10", "2026-12-10"));

        TestCallback<DebtPaymentEntity> paid = new TestCallback<>();
        debts.pay(debt.id, 2_000_000, 24_658, NOV_25, paid);
        DebtPaymentEntity payment = paid.awaitSuccess();

        TransactionEntity interest = db.transactionDao().findById(payment.transactionId);
        assertNotNull(interest);
        assertEquals(TransactionType.EXPENSE, interest.type);
        assertEquals(DefaultCategories.INTEREST_EXPENSE, interest.categoryId);
        assertEquals(24_658, interest.amountVnd);
        assertEquals(NOV_25, interest.date);

        DebtProgress progress = all().get(0);
        assertEquals(3_000_000, progress.remaining());
        assertEquals(Long.valueOf(NOV_25), progress.lastPaidDate);
    }

    @Test
    public void interestOfALentDebtBecomesIncomeAndPrincipalOnlyAddsNoTransaction() throws Exception {
        DebtEntity debt = save(debt(DebtEntity.LEND, 1_000_000, "2026-11-12", null));

        TestCallback<DebtPaymentEntity> principalOnly = new TestCallback<>();
        debts.pay(debt.id, 400_000, 0, NOV_25, principalOnly);
        assertNull(principalOnly.awaitSuccess().transactionId);

        TestCallback<DebtPaymentEntity> withInterest = new TestCallback<>();
        debts.pay(debt.id, 0, 5_000, NOV_25, withInterest);
        TransactionEntity interest = db.transactionDao().findById(withInterest.awaitSuccess().transactionId);
        assertEquals(TransactionType.INCOME, interest.type);
        assertEquals(DefaultCategories.INTEREST_INCOME, interest.categoryId);
        assertEquals(600_000, all().get(0).remaining());

        TestCallback<List<DebtPaymentEntity>> history = new TestCallback<>();
        debts.getPayments(debt.id, history);
        assertEquals(2, history.awaitSuccess().size());
    }

    @Test
    public void paymentsAndEditsCannotGoPastThePrincipal() throws Exception {
        DebtEntity debt = save(debt(DebtEntity.BORROW, 1_000_000, "2026-11-10", null));
        TestCallback<DebtPaymentEntity> first = new TestCallback<>();
        debts.pay(debt.id, 600_000, 0, NOV_25, first);
        first.awaitSuccess();

        TestCallback<DebtPaymentEntity> tooMuch = new TestCallback<>();
        debts.pay(debt.id, 400_001, 0, NOV_25, tooMuch);
        assertEquals(ApplicationProvider.getApplicationContext().getString(R.string.err_payment_too_much,
                        com.example.expensemanager.util.MoneyUtils.formatVND(400_000)),
                tooMuch.awaitError().getMessage());

        TestCallback<DebtPaymentEntity> nothing = new TestCallback<>();
        debts.pay(debt.id, 0, 0, NOV_25, nothing);
        nothing.awaitError();

        debt.amount = 500_000;
        TestCallback<DebtEntity> shrink = new TestCallback<>();
        debts.save(debt, shrink);
        shrink.awaitError();
        assertEquals(1_000_000, all().get(0).debt.amount);
    }

    @Test
    public void wrongDebtsAreRejectedAndDeletedOnesDisappear() throws Exception {
        TestCallback<DebtEntity> dueBeforeStart = new TestCallback<>();
        debts.save(debt(DebtEntity.BORROW, 1_000, "2026-11-10", "2026-11-09"), dueBeforeStart);
        dueBeforeStart.awaitError();

        DebtEntity blankName = debt(DebtEntity.LEND, 1_000, "2026-11-10", null);
        blankName.personName = "  ";
        TestCallback<DebtEntity> noName = new TestCallback<>();
        debts.save(blankName, noName);
        noName.awaitError();

        DebtEntity debt = save(debt(DebtEntity.LEND, 1_000, "2026-11-10", null));
        TestCallback<DebtPaymentEntity> paid = new TestCallback<>();
        debts.pay(debt.id, 500, 20, NOV_25, paid);
        String interestId = paid.awaitSuccess().transactionId;

        TestCallback<Void> deleted = new TestCallback<>();
        debts.delete(debt.id, deleted);
        deleted.awaitSuccess();
        assertTrue(all().isEmpty());
        assertTrue("Its interest no longer counts as income", db.transactionDao().findById(interestId).isDeleted);
        TestCallback<List<DebtPaymentEntity>> history = new TestCallback<>();
        debts.getPayments(debt.id, history);
        assertTrue(history.awaitSuccess().isEmpty());
    }

    private DebtEntity save(DebtEntity debt) throws InterruptedException {
        TestCallback<DebtEntity> callback = new TestCallback<>();
        debts.save(debt, callback);
        return callback.awaitSuccess();
    }

    private List<DebtProgress> all() throws InterruptedException {
        TestCallback<List<DebtProgress>> callback = new TestCallback<>();
        debts.getAll(callback);
        return callback.awaitSuccess();
    }

    private static DebtEntity debt(String type, long amount, String start, String due) {
        DebtEntity debt = new DebtEntity();
        debt.type = type;
        debt.personName = "Bình";
        debt.amount = amount;
        debt.interestRate = 12;
        debt.startDate = start;
        debt.dueDate = due;
        return debt;
    }
}
