package com.example.expensemanager;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertNotNull;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.expensemanager.ui.transaction.AddEditTransactionActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

/** Rotating while the tag sheet is open used to crash: the sheet had no empty constructor. */
@RunWith(AndroidJUnit4.class)
public class TagSheetRecreationTest {
    @Test
    public void tagSheetSurvivesRecreation() {
        try (ActivityScenario<AddEditTransactionActivity> scenario =
                     ActivityScenario.launch(AddEditTransactionActivity.class)) {
            onView(withId(R.id.btnSelectTags)).perform(scrollTo(), click());
            scenario.recreate();
            scenario.onActivity(activity -> assertNotNull(
                    activity.getSupportFragmentManager().findFragmentByTag("TagBottomSheet")));
        }
    }
}
