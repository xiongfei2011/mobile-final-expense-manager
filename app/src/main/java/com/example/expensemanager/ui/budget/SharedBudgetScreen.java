package com.example.expensemanager.ui.budget;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.R;
import com.example.expensemanager.data.model.BudgetProgress;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.data.shared.SharedBudget;
import com.example.expensemanager.data.shared.SharedBudgetRepository;
import com.example.expensemanager.data.shared.SharedExpense;
import com.example.expensemanager.ui.account.LoginActivity;
import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.ui.debt.DebtScreen;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.DateRanges;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.textfield.TextInputLayout;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Budgets shared with family or friends. Created once in MainActivity.onCreate; {@link #bind} runs
 * each time its layout is inflated and {@link #unbind} before it is removed.
 */
public class SharedBudgetScreen {
    private final AppCompatActivity activity;
    private final SharedBudgetRepository repository = new SharedBudgetRepository();
    // The personal budget cards: ✎ opens the actions, the bin deletes or leaves.
    private final BudgetAdapter adapter = new BudgetAdapter(this::showActions, this::confirmRemove);
    private final ActivityResultLauncher<String> notificationPermission;
    private final Map<String, SharedBudget> byId = new HashMap<>();
    /** Last seen spending per budget, to alert when another member's spending crosses 80% or 100%. */
    private final Map<String, Long> lastSpent = new HashMap<>();
    @Nullable
    private SharedBudgetRepository.Mine mine;
    @Nullable
    private View root;

    public SharedBudgetScreen(AppCompatActivity activity) {
        this.activity = activity;
        notificationPermission = activity.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> { });
        repository.observeMine().observe(activity, value -> {
            mine = value;
            byId.clear();
            List<BudgetProgress> cards = new ArrayList<>();
            List<BudgetProgress> crossed = new ArrayList<>();
            for (SharedBudget budget : value.budgets) {
                byId.put(budget.id, budget);
                BudgetProgress progress = budget.toProgress();
                cards.add(progress);
                Long before = lastSpent.put(budget.id, budget.spent);
                if (before != null && BudgetProgress.crossesAlert(before, budget.spent, budget.limitAmount)) {
                    crossed.add(progress);
                }
            }
            BudgetNotifier.notifyCrossed(activity, crossed);
            adapter.submitList(cards);
            render();
        });
    }

    public void bind(View screenRoot) {
        root = screenRoot;
        RecyclerView list = root.findViewById(R.id.rvSharedBudgets);
        list.setLayoutManager(new LinearLayoutManager(activity));
        list.setAdapter(adapter);
        root.findViewById(R.id.fabAddSharedBudget).setOnClickListener(v -> showAddChoice());
        root.findViewById(R.id.shared_budget_sign_in).setOnClickListener(v ->
                activity.startActivity(new Intent(activity, LoginActivity.class)));
        render();
    }

    public void unbind() {
        if (root != null) {
            // The adapter outlives the layout, so it must not keep the removed list alive.
            ((RecyclerView) root.findViewById(R.id.rvSharedBudgets)).setAdapter(null);
            root = null;
        }
    }

    private void render() {
        if (root == null) {
            return;
        }
        UiStateView state = root.findViewById(R.id.shared_budget_state);
        boolean signedIn = mine == null || mine.signedIn;
        boolean showState = mine != null && (!mine.signedIn || mine.error != null || mine.budgets.isEmpty());
        root.findViewById(R.id.shared_budget_empty_card).setVisibility(showState ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.shared_budget_sign_in).setVisibility(signedIn ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.fabAddSharedBudget).setVisibility(signedIn ? View.VISIBLE : View.GONE);
        if (mine == null) {
            state.showLoading();
        } else if (!mine.signedIn) {
            state.showEmpty(activity.getString(R.string.shared_budget_signed_out_title),
                    activity.getString(R.string.shared_budget_signed_out_message));
        } else if (mine.error != null) {
            state.showError(activity.getString(R.string.shared_budget_load_failed), null);
        } else if (mine.budgets.isEmpty()) {
            state.showEmpty(activity.getString(R.string.empty_shared_budget_title),
                    activity.getString(R.string.empty_shared_budget_message));
        }
    }

    private void showAddChoice() {
        askForNotifications();
        String[] choices = {activity.getString(R.string.shared_budget_create),
                activity.getString(R.string.shared_budget_join)};
        new AlertDialog.Builder(activity)
                .setItems(choices, (dialog, which) -> {
                    if (which == 0) {
                        showForm(R.string.shared_budget_create, R.string.shared_budget_name_hint,
                                R.string.shared_budget_name_required, null, R.string.shared_budget_limit_hint, 0,
                                false, form -> repository.create(form.name, form.amount, done(code -> {
                                    toast(R.string.shared_budget_created);
                                    invite(form.name, code);
                                })));
                    } else {
                        showForm(R.string.shared_budget_join, R.string.shared_budget_code_hint,
                                R.string.shared_budget_code_required, null, 0, 0, false,
                                form -> repository.join(form.name, new RepositoryCallback<Void>() {
                                    @Override
                                    public void onSuccess(Void result) {
                                        toast(R.string.shared_budget_joined);
                                    }

                                    @Override
                                    public void onError(Exception error) {
                                        toast(R.string.shared_budget_join_failed);
                                    }
                                }));
                    }
                })
                .show();
    }

    private void showActions(BudgetProgress card) {
        SharedBudget budget = byId.get(card.budget.id);
        if (budget == null) {
            return;
        }
        boolean owner = budget.isOwner(String.valueOf(SharedBudgetRepository.currentUid()));
        List<Integer> actions = new ArrayList<>(List.of(R.string.shared_budget_action_add_expense,
                R.string.shared_budget_action_expenses, R.string.shared_budget_action_members,
                R.string.shared_budget_action_invite));
        if (owner) {
            actions.add(R.string.shared_budget_action_edit);
        }
        String[] labels = new String[actions.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = activity.getString(actions.get(i));
        }
        new AlertDialog.Builder(activity)
                .setTitle(budget.name)
                .setItems(labels, (dialog, which) -> {
                    int action = actions.get(which);
                    if (action == R.string.shared_budget_action_add_expense) {
                        showForm(R.string.shared_budget_action_add_expense, 0, 0, null,
                                R.string.shared_budget_amount_hint, 0, true,
                                form -> repository.addExpense(budget, form.amount,
                                        form.note.isEmpty() ? null : form.note,
                                        done(ignored -> toast(R.string.shared_budget_expense_added))));
                    } else if (action == R.string.shared_budget_action_expenses) {
                        showExpenses(budget, owner);
                    } else if (action == R.string.shared_budget_action_members) {
                        showMembers(budget);
                    } else if (action == R.string.shared_budget_action_invite) {
                        invite(budget.name, budget.id);
                    } else {
                        showForm(R.string.shared_budget_action_edit, R.string.shared_budget_name_hint,
                                R.string.shared_budget_name_required, budget.name,
                                R.string.shared_budget_limit_hint, budget.limitAmount, false,
                                form -> repository.update(budget, form.name, form.amount,
                                        done(ignored -> toast(R.string.shared_budget_done))));
                    }
                })
                .show();
    }

    private void showExpenses(SharedBudget budget, boolean owner) {
        repository.getExpenses(budget, done(expenses -> {
            if (expenses.isEmpty()) {
                new AlertDialog.Builder(activity)
                        .setTitle(budget.name)
                        .setMessage(R.string.shared_budget_no_expenses)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
                return;
            }
            String me = SharedBudgetRepository.currentUid();
            String[] lines = new String[expenses.size()];
            for (int i = 0; i < lines.length; i++) {
                SharedExpense expense = expenses.get(i);
                String line = activity.getString(R.string.shared_budget_expense_line,
                        Instant.ofEpochMilli(expense.date).atZone(DateRanges.ZONE).format(DebtScreen.DAY),
                        expense.byName, CurrencyFormatter.formatVND(expense.amountVnd));
                lines[i] = expense.note == null ? line : line + "\n" + expense.note;
            }
            new AlertDialog.Builder(activity)
                    .setTitle(budget.name)
                    .setItems(lines, (dialog, which) -> {
                        SharedExpense expense = expenses.get(which);
                        // Only the spender or the owner may remove a spending (firestore.rules says the same).
                        if (owner || expense.byUid.equals(me)) {
                            confirmDeleteExpense(budget, expense);
                        }
                    })
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        }));
    }

    private void confirmDeleteExpense(SharedBudget budget, SharedExpense expense) {
        new AlertDialog.Builder(activity)
                .setMessage(activity.getString(R.string.shared_budget_expense_delete,
                        CurrencyFormatter.formatVND(expense.amountVnd)))
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        repository.deleteExpense(budget, expense, done(ignored -> { })))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void showMembers(SharedBudget budget) {
        StringBuilder names = new StringBuilder();
        for (Map.Entry<String, String> member : budget.memberNames.entrySet()) {
            if (names.length() > 0) {
                names.append('\n');
            }
            names.append(budget.isOwner(member.getKey())
                    ? activity.getString(R.string.shared_budget_owner_suffix, member.getValue())
                    : member.getValue());
        }
        new AlertDialog.Builder(activity)
                .setTitle(R.string.shared_budget_action_members)
                .setMessage(names)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    /** Opens the share sheet (Zalo, Messenger, Gmail, copy…) with the invite code. */
    private void invite(String name, String code) {
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, activity.getString(R.string.shared_budget_invite_text, name, code));
        activity.startActivity(Intent.createChooser(send, activity.getString(R.string.shared_budget_action_invite)));
    }

    private void confirmRemove(BudgetProgress card) {
        SharedBudget budget = byId.get(card.budget.id);
        if (budget == null) {
            return;
        }
        boolean owner = budget.isOwner(String.valueOf(SharedBudgetRepository.currentUid()));
        new AlertDialog.Builder(activity)
                .setTitle(owner ? R.string.shared_budget_delete_title : R.string.shared_budget_leave_title)
                .setMessage(activity.getString(owner ? R.string.shared_budget_delete_message
                        : R.string.shared_budget_leave_message, budget.name))
                .setPositiveButton(owner ? R.string.action_delete : R.string.shared_budget_leave, (dialog, which) -> {
                    if (owner) {
                        repository.delete(budget, done(ignored -> { }));
                    } else {
                        repository.leave(budget, done(ignored -> { }));
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** What the form returns: the name or code field, the amount field and the note field. */
    private static final class Form {
        final String name;
        final long amount;
        final String note;

        Form(String name, long amount, String note) {
            this.name = name;
            this.amount = amount;
            this.note = note;
        }
    }

    /**
     * One dialog for every form on this screen. A hint of 0 hides that field; {@code onSubmit} runs only
     * when the shown fields are valid. Like the other screens' quick dialogs, it closes on rotation.
     */
    private void showForm(@StringRes int title, @StringRes int nameHint, @StringRes int nameRequired,
                          @Nullable String name, @StringRes int amountHint, long amount, boolean withNote,
                          Consumer<Form> onSubmit) {
        View form = LayoutInflater.from(activity).inflate(R.layout.dialog_shared_budget, null);
        TextInputLayout nameLayout = form.findViewById(R.id.layoutSharedName);
        TextInputLayout amountLayout = form.findViewById(R.id.layoutSharedAmount);
        TextInputLayout noteLayout = form.findViewById(R.id.layoutSharedNote);
        EditText nameField = form.findViewById(R.id.edtSharedName);
        EditText amountField = form.findViewById(R.id.edtSharedAmount);
        EditText noteField = form.findViewById(R.id.edtSharedNote);
        setUp(nameLayout, nameHint);
        setUp(amountLayout, amountHint);
        setUp(noteLayout, withNote ? R.string.shared_budget_note_hint : 0);
        nameField.setText(name);
        amountField.setText(amount > 0 ? String.valueOf(amount) : null);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(form)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        dialog.setOnShowListener(shown -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nameText = nameField.getText().toString().trim();
            long amountValue = MoneyUtils.parseVnd(amountField.getText().toString());
            nameLayout.setError(null);
            amountLayout.setError(null);
            if (nameHint != 0 && nameText.isEmpty()) {
                nameLayout.setError(activity.getString(nameRequired));
                return;
            }
            if (amountHint != 0 && amountValue <= 0) {
                amountLayout.setError(activity.getString(R.string.shared_budget_amount_invalid));
                return;
            }
            onSubmit.accept(new Form(nameText, amountValue, noteField.getText().toString().trim()));
            dialog.dismiss();
        }));
        dialog.show();
    }

    private static void setUp(TextInputLayout layout, @StringRes int hint) {
        layout.setVisibility(hint == 0 ? View.GONE : View.VISIBLE);
        if (hint != 0) {
            layout.setHint(hint);
        }
    }

    /** Success runs {@code onSuccess}; a failure shows Firestore's message. */
    private <T> RepositoryCallback<T> done(Consumer<T> onSuccess) {
        return new RepositoryCallback<T>() {
            @Override
            public void onSuccess(T result) {
                onSuccess.accept(result);
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(activity.getApplicationContext(), error.getMessage(), Toast.LENGTH_LONG).show();
            }
        };
    }

    private void toast(@StringRes int message) {
        Toast.makeText(activity.getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    /** Alerts come as notifications, so ask while the user sets a shared budget up. */
    private void askForNotifications() {
        // Before Android 13 notifications need no runtime permission.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }
}
