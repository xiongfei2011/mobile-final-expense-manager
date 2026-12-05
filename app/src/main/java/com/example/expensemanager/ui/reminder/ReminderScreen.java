package com.example.expensemanager.ui.reminder;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.ReminderEntity;
import com.example.expensemanager.data.model.ReminderWithCategory;
import com.example.expensemanager.data.repository.ReminderRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.ui.debt.DebtScreen;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.DateRanges;
import com.google.android.material.color.MaterialColors;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * The payment reminders screen. Created once in MainActivity.onCreate; {@link #bind} runs each time
 * its layout is inflated and {@link #unbind} before it is removed.
 */
public class ReminderScreen {
    /** Same order as the reminder_types and reminder_repeats arrays. */
    static final List<String> TYPES = Arrays.asList(
            ReminderEntity.BILL, ReminderEntity.CREDIT_CARD, ReminderEntity.INSTALLMENT);
    static final List<String> REPEATS = Arrays.asList(
            ReminderEntity.REPEAT_NONE, ReminderEntity.REPEAT_MONTHLY, ReminderEntity.REPEAT_YEARLY);

    private final AppCompatActivity activity;
    private final ReminderAdapter adapter = new ReminderAdapter(this::showActions);
    private final ActivityResultLauncher<String> notificationPermission;
    @Nullable
    private View root;
    @Nullable
    private List<ReminderWithCategory> reminders;

    public ReminderScreen(AppCompatActivity activity) {
        this.activity = activity;
        // Must be registered before the activity starts, so it lives here and not in bind().
        notificationPermission = activity.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> { });
        ReminderRepository.getInstance(activity).observeAll().observe(activity, list -> {
            reminders = list;
            adapter.submitList(list);
            render();
        });
    }

    public void bind(View screenRoot) {
        root = screenRoot;
        RecyclerView list = root.findViewById(R.id.rvReminders);
        list.setLayoutManager(new LinearLayoutManager(activity));
        list.setAdapter(adapter);
        root.findViewById(R.id.fabAddReminder).setOnClickListener(v -> {
            // Reminders are notifications; before Android 13 they need no runtime permission.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
            ReminderEditDialog.newInstance(null).show(activity.getSupportFragmentManager(), ReminderEditDialog.TAG);
        });
        render();
    }

    public void unbind() {
        if (root != null) {
            // The adapter outlives the layout, so it must not keep the removed list alive.
            ((RecyclerView) root.findViewById(R.id.rvReminders)).setAdapter(null);
            root = null;
        }
    }

    private void render() {
        if (root == null || reminders == null) {
            return;
        }
        root.findViewById(R.id.reminder_empty_card).setVisibility(reminders.isEmpty() ? View.VISIBLE : View.GONE);
        if (reminders.isEmpty()) {
            ((UiStateView) root.findViewById(R.id.reminder_state)).showEmpty(
                    activity.getString(R.string.empty_reminder_title), activity.getString(R.string.empty_reminder_message));
        }
    }

    private void showActions(ReminderWithCategory item) {
        String paid = activity.getString(R.string.reminder_mark_paid);
        String edit = activity.getString(R.string.action_edit);
        List<String> actions = new ArrayList<>();
        if (item.reminder.isActive) {
            actions.add(paid);
        }
        actions.add(edit);
        actions.add(activity.getString(R.string.action_delete));
        new AlertDialog.Builder(activity)
                .setTitle(item.reminder.title)
                .setItems(actions.toArray(new String[0]), (dialog, which) -> {
                    String action = actions.get(which);
                    if (action.equals(paid)) {
                        ReminderPaidDialog.newInstance(item).show(activity.getSupportFragmentManager(), ReminderPaidDialog.TAG);
                    } else if (action.equals(edit)) {
                        ReminderEditDialog.newInstance(item.reminder)
                                .show(activity.getSupportFragmentManager(), ReminderEditDialog.TAG);
                    } else {
                        confirmDelete(item.reminder);
                    }
                })
                .show();
    }

    private void confirmDelete(ReminderEntity reminder) {
        Context app = activity.getApplicationContext();
        new AlertDialog.Builder(activity)
                .setTitle(R.string.action_delete)
                .setMessage(activity.getString(R.string.reminder_delete_message, reminder.title))
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        ReminderRepository.getInstance(app).delete(reminder.id, new RepositoryCallback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                Toast.makeText(app, R.string.reminder_deleted, Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onError(Exception error) {
                                Toast.makeText(app, error.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        }))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** One line for the notification: title, amount, due date. */
    static String describe(Context context, ReminderEntity reminder) {
        return context.getString(R.string.reminder_line, reminder.title, amountOf(context, reminder),
                DebtScreen.format(reminder.dueDate));
    }

    private static String amountOf(Context context, ReminderEntity reminder) {
        return reminder.amount != null ? CurrencyFormatter.formatVND(reminder.amount)
                : context.getString(R.string.reminder_no_amount);
    }

    static class ReminderAdapter extends ListAdapter<ReminderWithCategory, ReminderAdapter.Holder> {
        private final Consumer<ReminderWithCategory> onClick;

        ReminderAdapter(Consumer<ReminderWithCategory> onClick) {
            super(new DiffUtil.ItemCallback<ReminderWithCategory>() {
                @Override
                public boolean areItemsTheSame(@NonNull ReminderWithCategory a, @NonNull ReminderWithCategory b) {
                    return a.reminder.id.equals(b.reminder.id);
                }

                @Override
                public boolean areContentsTheSame(@NonNull ReminderWithCategory a, @NonNull ReminderWithCategory b) {
                    return a.reminder.updatedAt == b.reminder.updatedAt
                            && Objects.equals(a.categoryName, b.categoryName);
                }
            });
            this.onClick = onClick;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reminder, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            ReminderWithCategory item = getItem(position);
            ReminderEntity reminder = item.reminder;
            Context context = holder.itemView.getContext();
            holder.title.setText(reminder.title);
            String repeat = context.getResources().getStringArray(R.array.reminder_repeats)[
                    Math.max(0, REPEATS.indexOf(reminder.repeat))];
            holder.detail.setText(context.getString(R.string.reminder_detail, amountOf(context, reminder),
                    item.categoryName != null ? item.categoryName : context.getString(R.string.reminder_category_other),
                    repeat));

            LocalDate today = LocalDate.now(DateRanges.ZONE);
            boolean late = reminder.isActive && LocalDate.parse(reminder.dueDate).isBefore(today);
            holder.status.setText(!reminder.isActive ? context.getString(R.string.reminder_finished)
                    : context.getString(late ? R.string.reminder_overdue : R.string.reminder_due,
                    DebtScreen.format(reminder.dueDate)));
            holder.status.setTextColor(MaterialColors.getColor(holder.status, late
                    ? androidx.appcompat.R.attr.colorError : com.google.android.material.R.attr.colorOnSurfaceVariant));
            holder.itemView.setAlpha(reminder.isActive ? 1f : 0.6f);
            holder.itemView.setOnClickListener(v -> onClick.accept(item));
        }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView title;
            final TextView detail;
            final TextView status;

            Holder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.tvReminderTitle);
                detail = itemView.findViewById(R.id.tvReminderDetail);
                status = itemView.findViewById(R.id.tvReminderStatus);
            }
        }
    }
}
