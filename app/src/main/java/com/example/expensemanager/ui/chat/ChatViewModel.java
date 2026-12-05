package com.example.expensemanager.ui.chat;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.expensemanager.R;
import com.example.expensemanager.data.local.AppDatabase;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.model.DebtProgress;
import com.example.expensemanager.data.model.LocalUser;
import com.example.expensemanager.data.model.ReportRow;
import com.example.expensemanager.data.repository.ReportRepository;
import com.example.expensemanager.ui.report.MonthReport;
import com.example.expensemanager.ui.report.ReportInsights;
import com.example.expensemanager.util.AppExecutors;
import com.example.expensemanager.util.DateRanges;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The conversation; kept here so it survives rotation and switching tabs. */
public class ChatViewModel extends AndroidViewModel {
    private static final String TAG = "Chat";

    public static final class Message {
        final boolean fromUser;
        final String text;

        Message(boolean fromUser, String text) {
            this.fromUser = fromUser;
            this.text = text;
        }
    }

    private final MutableLiveData<List<Message>> messages;
    private final AppExecutors executors = AppExecutors.getInstance();

    public ChatViewModel(@NonNull Application application) {
        super(application);
        messages = new MutableLiveData<>(Collections.singletonList(new Message(false,
                application.getString(R.string.chat_greeting) + "\n\n" + ChatBot.help(application))));
    }

    public LiveData<List<Message>> getMessages() {
        return messages;
    }

    /** Shows the question now and the answer once the data is read off the main thread. */
    public void ask(String question) {
        add(new Message(true, question));
        executors.io().execute(() -> {
            String answer;
            try {
                answer = answer(question);
            } catch (RuntimeException error) {
                Log.w(TAG, "Answer failed", error);
                answer = getApplication().getString(R.string.chat_failed);
            }
            String reply = answer;
            executors.main().execute(() -> add(new Message(false, reply)));
        });
    }

    private String answer(String question) {
        Application app = getApplication();
        YearMonth current = YearMonth.now(DateRanges.ZONE);
        YearMonth month = ChatBot.monthOf(app, question, current);
        AppDatabase db = AppDatabase.getInstance(app);
        DateRanges.Range range = DateRanges.month(month);
        // The months before the asked one too, for "so với tháng trước", as the Report tab does.
        long from = DateRanges.month(month.minusMonths(ReportRepository.COMPARED_MONTHS - 1)).from;
        List<ReportRow> rows = db.reportDao().getRows(LocalUser.ID, from, range.to);
        MonthReport report = new MonthReport(month, rows);
        List<BudgetProgress> budgets = db.budgetDao().getProgress(LocalUser.ID, month.toString(), range.from, range.to);
        List<DebtProgress> debts = db.debtDao().getProgress(LocalUser.ID);
        List<String> insights = report.isEmpty() ? Collections.emptyList() : ReportInsights.describe(app, report);
        return ChatBot.answer(app, question, current, LocalDate.now(DateRanges.ZONE),
                new ChatBot.Data(report, budgets, debts, insights));
    }

    private void add(Message message) {
        List<Message> next = new ArrayList<>(messages.getValue());
        next.add(message);
        messages.setValue(next);
    }
}
