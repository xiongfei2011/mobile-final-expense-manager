package com.example.expensemanager.ui.transaction;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.widget.Spinner;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensemanager.MainActivity;
import com.example.expensemanager.R;
import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.model.ExchangeRateEntity;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.TransactionEntity;
import com.example.expensemanager.data.repository.ExchangeRateRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.settings.AppSettings;
import com.example.expensemanager.util.MoneyUtils;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class Issue7And8UiTest {
    private Context context;
    private AppDatabase db;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        db = AppDatabase.getInstance(context);
        AppSettings.setDisplayCurrency(context, MoneyUtils.VND);
        db.runInTransaction(() -> {
            db.getOpenHelper().getWritableDatabase().execSQL("DELETE FROM transaction_tags");
            db.getOpenHelper().getWritableDatabase().execSQL("DELETE FROM transactions");
            db.getOpenHelper().getWritableDatabase().execSQL("DELETE FROM exchange_rates");
        });
    }

    @After
    public void tearDown() {
        AppSettings.setDisplayCurrency(context, MoneyUtils.VND);
    }

    @Test
    public void issue7_categorySuggestionRespectsTypeManualPickAndUnrecognizedText() {
        try (ActivityScenario<AddEditTransactionActivity> scenario =
                     ActivityScenario.launch(AddEditTransactionActivity.class)) {
            // Clear keyword match -> auto-suggests & selects "Đi lại".
            onView(withId(R.id.edtNote)).perform(replaceText("Đổ xăng Grab"), closeSoftKeyboard());
            onView(withId(R.id.chipCategorySuggestion))
                    .check(matches(isDisplayed()))
                    .check(matches(withText(containsString("Đi lại"))));
            scenario.onActivity(activity -> {
                Spinner spinner = activity.findViewById(R.id.spinnerCategory);
                assertEquals("Đi lại", spinner.getSelectedItem().toString());
            });

            // Switch to INCOME -> suggestion switches to INCOME category ("Lương").
            onView(withId(R.id.edtNote)).perform(replaceText("Nhận lương tháng 11"), closeSoftKeyboard());
            onView(withId(R.id.btnTypeIncome)).perform(click());
            onView(withId(R.id.chipCategorySuggestion))
                    .check(matches(isDisplayed()))
                    .check(matches(withText(containsString("Lương"))));

            // Switch back to EXPENSE, manually pick "Giải trí", then type food note: must NOT overwrite manual pick.
            onView(withId(R.id.btnTypeExpense)).perform(click());
            onView(withId(R.id.spinnerCategory)).perform(click());
            onData(allOf(is(instanceOf(String.class)), is("Giải trí"))).perform(click());

            onView(withId(R.id.edtNote)).perform(replaceText("Ăn sáng uống cà phê"), closeSoftKeyboard());
            scenario.onActivity(activity -> {
                Spinner spinner = activity.findViewById(R.id.spinnerCategory);
                assertEquals("Giải trí", spinner.getSelectedItem().toString());
            });
            // User can still tap suggestion chip to accept "Ăn uống".
            onView(withId(R.id.chipCategorySuggestion))
                    .check(matches(isDisplayed()))
                    .check(matches(withText(containsString("Chạm để chọn"))))
                    .perform(click());
            scenario.onActivity(activity -> {
                Spinner spinner = activity.findViewById(R.id.spinnerCategory);
                assertEquals("Ăn uống", spinner.getSelectedItem().toString());
            });

            // Unrecognized text hides suggestion chip; manual save still works.
            onView(withId(R.id.edtNote)).perform(replaceText("xyz không rõ"), closeSoftKeyboard());
            onView(withId(R.id.chipCategorySuggestion)).check(matches(not(isDisplayed())));
            onView(withId(R.id.edtAmount)).perform(replaceText("50000"), closeSoftKeyboard());
            onView(withId(R.id.btnSaveTransaction)).perform(click());
        }

        List<TransactionEntity> saved = db.transactionDao().getVisibleInRange(
                LocalUser.ID, 0, Long.MAX_VALUE);
        assertEquals(1, saved.size());
        assertEquals("sys_food", saved.get(0).categoryId);
        assertEquals(50_000L, saved.get(0).amountVnd);
    }

    @Test
    public void issue8_multiCurrencySaveAndDisplayCurrencyAcrossDashboardAndReport() {
        // Seed USD rate = 25400 so conversion is deterministic.
        ExchangeRateEntity usd = new ExchangeRateEntity();
        usd.currency = "USD";
        usd.rateToVnd = "25400";
        usd.updatedAt = System.currentTimeMillis();
        db.exchangeRateDao().upsertAll(Collections.singletonList(usd));

        try (ActivityScenario<AddEditTransactionActivity> scenario =
                     ActivityScenario.launch(AddEditTransactionActivity.class)) {
            onView(withId(R.id.spinnerCurrency)).perform(click());
            onData(allOf(is(instanceOf(String.class)), is("USD"))).perform(click());
            onView(withId(R.id.edtAmount)).perform(replaceText("20.00"), closeSoftKeyboard());
            onView(withId(R.id.tvExchangeRateInfo))
                    .check(matches(isDisplayed()))
                    .check(matches(withText(containsString("508.000"))));
            onView(withId(R.id.edtNote)).perform(replaceText("Mua cà phê"), closeSoftKeyboard());
            onView(withId(R.id.btnSaveTransaction)).perform(click());
        }

        List<TransactionEntity> saved = db.transactionDao().getVisibleInRange(
                LocalUser.ID, 0, Long.MAX_VALUE);
        assertEquals(1, saved.size());
        assertEquals("USD", saved.get(0).currency);
        assertEquals(2_000L, saved.get(0).amount);
        assertEquals(508_000L, saved.get(0).amountVnd);

        // Switch display currency to USD and verify Dashboard & Report convert while keeping original tx text.
        AppSettings.setDisplayCurrency(context, "USD");
        try (ActivityScenario<MainActivity> main = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.dashboard_expense)).check(matches(withText("20,00 USD")));
            onView(withId(R.id.dashboard_currency_note))
                    .check(matches(isDisplayed()))
                    .check(matches(withText(containsString("Hiển thị theo USD"))));
            onView(withId(R.id.tvTxAmount)).check(matches(withText(containsString("-20,00 USD"))));

            onView(withId(R.id.navigation_report)).perform(click());
            onView(withId(R.id.report_expense)).check(matches(withText("20,00 USD")));
            onView(withId(R.id.report_currency_note))
                    .check(matches(isDisplayed()))
                    .check(matches(withText(containsString("Hiển thị theo USD"))));

            // Verify missing rate never defaults to 1: pick EUR when EUR has no rate row -> falls back to VND.
            db.getOpenHelper().getWritableDatabase().execSQL("DELETE FROM exchange_rates WHERE currency = 'EUR'");
            AppSettings.setDisplayCurrency(context, "EUR");
            onView(withId(R.id.navigation_dashboard)).perform(click());
            onView(withId(R.id.dashboard_expense)).check(matches(withText(containsString("508.000"))));
            onView(withId(R.id.dashboard_currency_note))
                    .check(matches(withText(containsString("đang hiển thị theo VND"))));
        }
    }

    @Test
    public void issue8_liveExchangeRateFetchPopulatesDatabase() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Long> timestamp = new AtomicReference<>();
        AtomicReference<Exception> errorRef = new AtomicReference<>();

        ExchangeRateRepository.getInstance(context).refreshNow(new RepositoryCallback<Long>() {
            @Override
            public void onSuccess(Long result) {
                timestamp.set(result);
                latch.countDown();
            }

            @Override
            public void onError(Exception error) {
                errorRef.set(error);
                latch.countDown();
            }
        });

        assertTrue("Exchange rate fetch timed out", latch.await(15, TimeUnit.SECONDS));
        assertFalse("Live fetch failed: " + errorRef.get(), errorRef.get() != null);
        assertNotNull(timestamp.get());
        ExchangeRateEntity usd = db.exchangeRateDao().findByCurrency("USD");
        assertNotNull("USD rate should be saved after live fetch", usd);
        assertTrue(new BigDecimal(usd.rateToVnd).compareTo(new BigDecimal("10000")) > 0);
    }
}
