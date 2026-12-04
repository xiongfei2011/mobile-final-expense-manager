package com.example.expensemanager.ui.debt;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.DebtEntity;
import com.example.expensemanager.data.model.DebtPaymentEntity;
import com.example.expensemanager.data.model.DebtProgress;
import com.example.expensemanager.data.repository.DebtRepository;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.DateRanges;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The Loans screen. Created once in MainActivity.onCreate; {@link #bind} runs each time its
 * layout is inflated and {@link #unbind} before it is removed.
 */
public class DebtScreen {
    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AppCompatActivity activity;
    private final DebtAdapter adapter = new DebtAdapter(this::showActions);
    private final ActivityResultLauncher<String> notificationPermission;
    @Nullable
    private View root;
    @Nullable
    private List<DebtProgress> debts;

    public DebtScreen(AppCompatActivity activity) {
        this.activity = activity;
        // Must be registered before the activity starts, so it lives here and not in bind().
        notificationPermission = activity.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> { });
        DebtRepository.getInstance(activity).observeAll().observe(activity, list -> {
            debts = list;
            adapter.submitList(list);
            render();
        });
    }

    public void bind(View screenRoot) {
        root = screenRoot;
        RecyclerView list = root.findViewById(R.id.rvDebts);
        list.setLayoutManager(new LinearLayoutManager(activity));
        list.setAdapter(adapter);
        root.findViewById(R.id.fabAddDebt).setOnClickListener(v -> {
            // Due-date reminders are notifications; before Android 13 they need no runtime permission.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
            DebtEditDialog.newInstance(null).show(activity.getSupportFragmentManager(), DebtEditDialog.TAG);
        });
        render();
    }

    public void unbind() {
        if (root != null) {
            // The adapter outlives the layout, so it must not keep the removed list alive.
            ((RecyclerView) root.findViewById(R.id.rvDebts)).setAdapter(null);
            root = null;
        }
    }

    private void render() {
        if (root == null || debts == null) {
            return;
        }
        long owe = 0;
        long owed = 0;
        for (DebtProgress debt : debts) {
            if (DebtEntity.BORROW.equals(debt.debt.type)) {
                owe += debt.remaining();
            } else {
                owed += debt.remaining();
            }
        }
        TextView summary = root.findViewById(R.id.debt_summary);
        summary.setVisibility(debts.isEmpty() ? View.GONE : View.VISIBLE);
        summary.setText(activity.getString(R.string.debt_summary,
                CurrencyFormatter.formatVND(owe), CurrencyFormatter.formatVND(owed)));
        root.findViewById(R.id.debt_empty_card).setVisibility(debts.isEmpty() ? View.VISIBLE : View.GONE);
        if (debts.isEmpty()) {
            ((UiStateView) root.findViewById(R.id.debt_state)).showEmpty(
                    activity.getString(R.string.empty_debt_title), activity.getString(R.string.empty_debt_message));
        }
    }

    private void showActions(DebtProgress progress) {
        boolean borrowed = DebtEntity.BORROW.equals(progress.debt.type);
        String pay = activity.getString(borrowed ? R.string.debt_pay : R.string.debt_collect);
        String history = activity.getString(R.string.debt_history);
        String edit = activity.getString(R.string.action_edit);
        List<String> actions = new ArrayList<>();
        if (!progress.isDone()) {
            actions.add(pay);
        }
        if (progress.lastPaidDate != null) {
            actions.add(history);
        }
        actions.add(edit);
        actions.add(activity.getString(R.string.action_delete));
        new AlertDialog.Builder(activity)
                .setTitle(titleOf(activity, progress.debt))
                .setItems(actions.toArray(new String[0]), (dialog, which) -> {
                    String action = actions.get(which);
                    if (action.equals(pay)) {
                        DebtPaymentDialog.newInstance(progress.debt.id)
                                .show(activity.getSupportFragmentManager(), DebtPaymentDialog.TAG);
                    } else if (action.equals(history)) {
                        showHistory(progress.debt);
                    } else if (action.equals(edit)) {
                        DebtEditDialog.newInstance(progress.debt)
                                .show(activity.getSupportFragmentManager(), DebtEditDialog.TAG);
                    } else {
                        confirmDelete(progress.debt);
                    }
                })
                .show();
    }

    private void showHistory(DebtEntity debt) {
        DebtRepository.getInstance(activity).getPayments(debt.id, new RepositoryCallback<List<DebtPaymentEntity>>() {
            @Override
            public void onSuccess(List<DebtPaymentEntity> payments) {
                StringBuilder lines = new StringBuilder();
                for (DebtPaymentEntity payment : payments) {
                    if (lines.length() > 0) {
                        lines.append(System.lineSeparator());
                    }
                    lines.append(activity.getString(R.string.debt_history_line,
                            Instant.ofEpochMilli(payment.paidDate).atZone(DateRanges.ZONE).format(DAY),
                            CurrencyFormatter.formatVND(payment.amount),
                            CurrencyFormatter.formatVND(payment.interestAmount)));
                }
                new AlertDialog.Builder(activity)
                        .setTitle(R.string.debt_history)
                        .setMessage(lines)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(activity.getApplicationContext(), error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmDelete(DebtEntity debt) {
        Context app = activity.getApplicationContext();
        new AlertDialog.Builder(activity)
                .setTitle(R.string.action_delete)
                .setMessage(activity.getString(R.string.debt_delete_message, debt.personName))
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        DebtRepository.getInstance(app).delete(debt.id, new RepositoryCallback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                Toast.makeText(app, R.string.debt_deleted, Toast.LENGTH_SHORT).show();
                            }

                            @Override
                            public void onError(Exception error) {
                                Toast.makeText(app, error.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        }))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    public static String titleOf(Context context, DebtEntity debt) {
        return context.getString(DebtEntity.BORROW.equals(debt.type)
                ? R.string.debt_title_borrow : R.string.debt_title_lend, debt.personName);
    }

    public static String format(String isoDate) {
        return LocalDate.parse(isoDate).format(DAY);
    }

    static class DebtAdapter extends ListAdapter<DebtProgress, DebtAdapter.Holder> {
        private final Consumer<DebtProgress> onClick;

        DebtAdapter(Consumer<DebtProgress> onClick) {
            super(new DiffUtil.ItemCallback<DebtProgress>() {
                @Override
                public boolean areItemsTheSame(@NonNull DebtProgress a, @NonNull DebtProgress b) {
                    return a.debt.id.equals(b.debt.id);
                }

                @Override
                public boolean areContentsTheSame(@NonNull DebtProgress a, @NonNull DebtProgress b) {
                    return a.paid == b.paid && a.debt.updatedAt == b.debt.updatedAt;
                }
            });
            this.onClick = onClick;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_debt, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            DebtProgress progress = getItem(position);
            Context context = holder.itemView.getContext();
            holder.title.setText(titleOf(context, progress.debt));
            holder.bar.setProgress((int) (progress.paid * 100 / progress.debt.amount));
            holder.paid.setText(context.getString(R.string.debt_paid_of,
                    CurrencyFormatter.formatVND(progress.paid), CurrencyFormatter.formatVND(progress.debt.amount)));
            holder.remaining.setText(context.getString(R.string.debt_remaining,
                    CurrencyFormatter.formatVND(progress.remaining())));

            LocalDate today = LocalDate.now(DateRanges.ZONE);
            String status = progress.isDone() ? context.getString(R.string.debt_done)
                    : progress.debt.dueDate == null ? null
                    : context.getString(progress.isOverdue(today) ? R.string.debt_overdue : R.string.debt_due,
                    format(progress.debt.dueDate));
            holder.status.setVisibility(status == null ? View.GONE : View.VISIBLE);
            holder.status.setText(status);
            holder.status.setTextColor(MaterialColors.getColor(holder.status, progress.isOverdue(today)
                    ? androidx.appcompat.R.attr.colorError : com.google.android.material.R.attr.colorOnSurfaceVariant));
            holder.itemView.setOnClickListener(v -> onClick.accept(progress));
        }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView title;
            final LinearProgressIndicator bar;
            final TextView paid;
            final TextView remaining;
            final TextView status;

            Holder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.tvDebtTitle);
                bar = itemView.findViewById(R.id.progressDebt);
                paid = itemView.findViewById(R.id.tvDebtPaid);
                remaining = itemView.findViewById(R.id.tvDebtRemaining);
                status = itemView.findViewById(R.id.tvDebtStatus);
            }
        }
    }
}
