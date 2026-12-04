package com.example.expensemanager;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;

import com.example.expensemanager.ui.common.UiStateView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class NavigationTest {
    @Test
    public void mainTabsReselectBackAndRecreate() throws IOException {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            assertScreen(scenario, R.string.title_dashboard, R.id.navigation_dashboard);
            screenshot("01-dashboard");
            int[] tabs = {R.id.navigation_transaction, R.id.navigation_budget,
                    R.id.navigation_report, R.id.navigation_more};
            int[] titles = {R.string.title_transaction, R.string.title_budget,
                    R.string.title_report, R.string.title_more};
            String[] names = {"02-transactions", "03-budget", "04-report", "05-more"};
            for (int index = 0; index < tabs.length; index++) {
                onView(withId(tabs[index])).perform(click());
                assertScreen(scenario, titles[index], tabs[index]);
                screenshot(names[index]);
                AtomicReference<View> original = new AtomicReference<>();
                scenario.onActivity(activity -> original.set(
                        ((FrameLayout) activity.findViewById(R.id.screen_container)).getChildAt(0)));
                for (int repeat = 0; repeat < 5; repeat++) {
                    onView(withId(tabs[index])).perform(click());
                }
                scenario.onActivity(activity -> assertSame(original.get(),
                        ((FrameLayout) activity.findViewById(R.id.screen_container)).getChildAt(0)));
                scenario.recreate();
                assertScreen(scenario, titles[index], tabs[index]);
                pressBack();
                assertScreen(scenario, R.string.title_dashboard, R.id.navigation_dashboard);
            }
            // The overview has no enabled custom Back callback; Android handles leaving the task.
            scenario.onActivity(activity -> assertTrue(
                    !activity.getOnBackPressedDispatcher().hasEnabledCallbacks()));
        }
    }

    @Test
    public void moreChildrenReturnWithBothBackActionsAndSurviveRecreation() throws IOException {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.navigation_more)).perform(click());
            int[] items = {R.id.more_debt, R.id.more_reminder, R.id.more_group, R.id.more_settings};
            int[] titles = {R.string.title_debt, R.string.title_reminder,
                    R.string.title_group, R.string.title_settings};
            String[] names = {"06-debt", "07-reminders", "08-groups", "09-settings"};
            for (int index = 0; index < items.length; index++) {
                onView(withId(items[index])).perform(scrollTo(), click());
                assertScreen(scenario, titles[index], R.id.navigation_more);
                onView(withId(R.id.bottom_navigation)).check(matches(not(isDisplayed())));
                screenshot(names[index]);
                scenario.recreate();
                assertScreen(scenario, titles[index], R.id.navigation_more);
                onView(withContentDescription(R.string.navigate_back)).perform(click());
                assertScreen(scenario, R.string.title_more, R.id.navigation_more);
                onView(withId(items[index])).perform(scrollTo(), click());
                pressBack();
                assertScreen(scenario, R.string.title_more, R.id.navigation_more);
            }
        }
    }

    @Test
    public void rotationKeepsTabAndChild() throws IOException, TimeoutException {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.navigation_budget)).perform(click());
            rotate(scenario, ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
                    Configuration.ORIENTATION_LANDSCAPE);
            assertScreen(scenario, R.string.title_budget, R.id.navigation_budget);
            screenshot("10-budget-landscape");
            onView(withId(R.id.navigation_more)).perform(click());
            onView(withId(R.id.more_debt)).perform(scrollTo(), click());
            rotate(scenario, ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
                    Configuration.ORIENTATION_PORTRAIT);
            assertScreen(scenario, R.string.title_debt, R.id.navigation_more);
            onView(withContentDescription(R.string.navigate_back)).perform(click());
            assertScreen(scenario, R.string.title_more, R.id.navigation_more);
        }
    }

    @Test
    public void sharedStatesRenderAndRetryOnlyRunsCallback() throws IOException {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            AtomicInteger retries = new AtomicInteger();
            // No screen uses the placeholder any more: show the state view alone, away from live data.
            AtomicReference<UiStateView> state = new AtomicReference<>();
            onView(withId(R.id.navigation_more)).perform(click());
            scenario.onActivity(activity -> {
                FrameLayout container = activity.findViewById(R.id.screen_container);
                container.removeAllViews();
                state.set(new UiStateView(activity));
                container.addView(state.get());
                state.get().showLoading();
            });
            onView(withId(R.id.state_progress)).check(matches(isDisplayed()));
            onView(withId(R.id.state_title)).check(matches(withText(R.string.state_loading_title)));
            onView(withId(R.id.state_retry)).check(matches(not(isDisplayed())));
            screenshot("11-loading");
            scenario.onActivity(activity -> state.get().showError(retries::incrementAndGet));
            onView(withId(R.id.state_title)).check(matches(withText(R.string.state_error_title)));
            onView(withId(R.id.state_progress)).check(matches(not(isDisplayed())));
            screenshot("12-error");
            onView(withId(R.id.state_retry)).perform(click());
            assertEquals(1, retries.get());
            scenario.onActivity(activity -> state.get().showEmpty(
                    activity.getText(R.string.state_empty_title),
                    activity.getText(R.string.state_empty_message)));
            onView(withId(R.id.state_retry)).check(matches(not(isDisplayed())));
            onView(withId(R.id.state_icon)).check(matches(isDisplayed()));
            onView(withId(R.id.state_title)).check(matches(withText(R.string.state_empty_title)));
            screenshot("13-empty");
        }
    }

    private static void assertScreen(ActivityScenario<MainActivity> scenario, int title, int menuId) {
        scenario.onActivity(activity -> {
            MaterialToolbar toolbar = activity.findViewById(R.id.toolbar);
            BottomNavigationView navigation = activity.findViewById(R.id.bottom_navigation);
            assertEquals(activity.getString(title), toolbar.getTitle().toString());
            assertEquals(menuId, navigation.getSelectedItemId());
            assertEquals(1, ((FrameLayout) activity.findViewById(R.id.screen_container)).getChildCount());
        });
    }

    private static void rotate(ActivityScenario<MainActivity> scenario, int requested, int expected)
            throws TimeoutException {
        scenario.onActivity(activity -> activity.setRequestedOrientation(requested));
        // Wait for the configuration change, not an arbitrary fixed delay.
        long deadline = System.currentTimeMillis() + 5000;
        AtomicInteger orientation = new AtomicInteger();
        do {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> orientation.set(
                    activity.getResources().getConfiguration().orientation));
            if (orientation.get() == expected) {
                // The new activity is up before the rotation animation ends; a tap during it is lost (seen on MIUI).
                InstrumentationRegistry.getInstrumentation().getUiAutomation().waitForIdle(500, 5000);
                return;
            }
            android.os.SystemClock.sleep(100);
        } while (System.currentTimeMillis() < deadline);
        assertEquals(expected, orientation.get());
    }

    private static void screenshot(String name) throws IOException {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        File directory = new File(InstrumentationRegistry.getInstrumentation()
                .getTargetContext().getExternalFilesDir(null), "p03");
        assertTrue(directory.isDirectory() || directory.mkdirs());
        // Draws the app's own window: MIUI refuses system screenshots for seconds at a time.
        AtomicReference<Bitmap> shot = new AtomicReference<>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            View decor = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                    .iterator().next().getWindow().getDecorView();
            Bitmap drawn = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
            decor.draw(new Canvas(drawn));
            shot.set(drawn);
        });
        Bitmap bitmap = shot.get();
        try (FileOutputStream output = new FileOutputStream(new File(directory, name + ".png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output));
        } finally {
            bitmap.recycle();
        }
    }
}
