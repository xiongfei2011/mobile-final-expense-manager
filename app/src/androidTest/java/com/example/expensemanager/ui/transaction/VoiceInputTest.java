package com.example.expensemanager.ui.transaction;

import static org.junit.Assert.assertEquals;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.IntentFilter;
import android.speech.RecognizerIntent;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.expensemanager.R;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Collections;

/** The speech screen is stubbed: its sentence must fill amount and note and show a category suggestion. */
@RunWith(AndroidJUnit4.class)
public class VoiceInputTest {

    @Test
    public void spokenNoteSuggestsACategory() throws Exception {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Intent heard = new Intent().putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS,
                new ArrayList<>(Collections.singletonList("ăn trưa 50.000đ")));
        Instrumentation.ActivityMonitor speech = instrumentation.addMonitor(
                new IntentFilter(RecognizerIntent.ACTION_RECOGNIZE_SPEECH),
                new Instrumentation.ActivityResult(Activity.RESULT_OK, heard), true);
        try (ActivityScenario<AddEditTransactionActivity> scenario =
                     ActivityScenario.launch(AddEditTransactionActivity.class)) {
            Thread.sleep(1500); // categories load from Room
            scenario.onActivity(a -> a.findViewById(R.id.btnVoiceInput).performClick());
            Thread.sleep(1500);
            scenario.onActivity(a -> {
                assertEquals("50000", ((EditText) a.findViewById(R.id.edtAmount)).getText().toString());
                assertEquals("ăn trưa", ((EditText) a.findViewById(R.id.edtNote)).getText().toString());
                TextView chip = a.findViewById(R.id.chipCategorySuggestion);
                assertEquals("chip: " + chip.getText(), View.VISIBLE, chip.getVisibility());
            });
        } finally {
            instrumentation.removeMonitor(speech);
        }
    }
}
