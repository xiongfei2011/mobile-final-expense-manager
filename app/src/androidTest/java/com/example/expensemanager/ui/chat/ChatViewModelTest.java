package com.example.expensemanager.ui.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import androidx.lifecycle.Observer;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Asks the assistant against the phone's own database (read only), so the real queries run. */
@RunWith(AndroidJUnit4.class)
public class ChatViewModelTest {
    @Test
    public void everySuggestedQuestionGetsAnAnswer() throws Exception {
        Application app = ApplicationProvider.getApplicationContext();
        for (String question : app.getResources().getStringArray(com.example.expensemanager.R.array.chat_suggestions)) {
            String answer = ask(new ChatViewModel(app), question);
            assertFalse(question + " -> " + answer, answer.startsWith("Mình chưa hiểu"));
            assertFalse(question + " -> " + answer, answer.equals(app.getString(com.example.expensemanager.R.string.chat_failed)));
        }
    }

    @Test
    public void spendingAnswerNamesTheMonth() throws Exception {
        String answer = ask(new ChatViewModel(ApplicationProvider.getApplicationContext()), "Tháng này chi bao nhiêu?");
        assertTrue(answer, answer.startsWith("Tháng này"));
    }

    /** The greeting, the question, then the answer: waits for the third message. */
    private static String ask(ChatViewModel viewModel, String question) throws InterruptedException {
        CountDownLatch answered = new CountDownLatch(1);
        AtomicReference<String> answer = new AtomicReference<>();
        Observer<List<ChatViewModel.Message>> observer = list -> {
            if (list.size() == 3) {
                answer.set(list.get(2).text);
                answered.countDown();
            }
        };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            viewModel.getMessages().observeForever(observer);
            viewModel.ask(question);
        });
        assertTrue("No answer in time", answered.await(10, TimeUnit.SECONDS));
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> viewModel.getMessages().removeObserver(observer));
        assertEquals(question, viewModel.getMessages().getValue().get(1).text);
        return answer.get();
    }
}
