package com.example.expensemanager.ui.group;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.R;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.data.shared.Group;
import com.example.expensemanager.data.shared.GroupExpense;
import com.example.expensemanager.data.shared.GroupMath;
import com.example.expensemanager.data.shared.GroupRepository;
import com.example.expensemanager.data.shared.Mine;
import com.example.expensemanager.data.shared.SharedBudgetRepository;
import com.example.expensemanager.ui.account.LoginActivity;
import com.example.expensemanager.ui.common.FormDialog;
import com.example.expensemanager.ui.common.UiStateView;
import com.example.expensemanager.ui.debt.DebtScreen;
import com.example.expensemanager.util.CurrencyFormatter;
import com.example.expensemanager.util.DateRanges;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Groups that split spending, e.g. a trip. Created once in MainActivity.onCreate; {@link #bind} runs
 * each time its layout is inflated and {@link #unbind} before it is removed.
 */
public class GroupScreen {
    private final AppCompatActivity activity;
    private final GroupRepository repository = new GroupRepository();
    private final GroupAdapter adapter = new GroupAdapter();
    @Nullable
    private Mine<Group> mine;
    @Nullable
    private View root;

    public GroupScreen(AppCompatActivity activity) {
        this.activity = activity;
        repository.observeMine().observe(activity, value -> {
            mine = value;
            adapter.submitList(value.items);
            render();
        });
    }

    public void bind(View screenRoot) {
        root = screenRoot;
        RecyclerView list = root.findViewById(R.id.rvGroups);
        list.setLayoutManager(new LinearLayoutManager(activity));
        list.setAdapter(adapter);
        root.findViewById(R.id.fabAddGroup).setOnClickListener(v -> showAddChoice());
        root.findViewById(R.id.group_sign_in).setOnClickListener(v ->
                activity.startActivity(new Intent(activity, LoginActivity.class)));
        render();
    }

    public void unbind() {
        if (root != null) {
            // The adapter outlives the layout, so it must not keep the removed list alive.
            ((RecyclerView) root.findViewById(R.id.rvGroups)).setAdapter(null);
            root = null;
        }
    }

    private void render() {
        if (root == null) {
            return;
        }
        UiStateView state = root.findViewById(R.id.group_state);
        boolean signedIn = mine == null || mine.signedIn;
        boolean showState = mine != null && (!mine.signedIn || mine.error != null || mine.items.isEmpty());
        root.findViewById(R.id.group_empty_card).setVisibility(showState ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.group_sign_in).setVisibility(signedIn ? View.GONE : View.VISIBLE);
        root.findViewById(R.id.fabAddGroup).setVisibility(signedIn ? View.VISIBLE : View.GONE);
        if (mine == null) {
            state.showLoading();
        } else if (!mine.signedIn) {
            state.showEmpty(activity.getString(R.string.shared_budget_signed_out_title),
                    activity.getString(R.string.group_signed_out_message));
        } else if (mine.error != null) {
            state.showError(activity.getString(R.string.group_load_failed), null);
        } else if (mine.items.isEmpty()) {
            state.showEmpty(activity.getString(R.string.empty_group_title),
                    activity.getString(R.string.empty_group_message));
        }
    }

    private void showAddChoice() {
        String[] choices = {activity.getString(R.string.group_create), activity.getString(R.string.shared_budget_join)};
        new AlertDialog.Builder(activity)
                .setItems(choices, (dialog, which) -> {
                    if (which == 0) {
                        FormDialog.show(activity, R.string.group_create, R.string.group_name_hint,
                                R.string.group_name_required, null, 0, 0, false, null,
                                form -> repository.create(form.name, done(code -> {
                                    toast(R.string.group_created);
                                    invite(form.name, code);
                                })));
                    } else {
                        FormDialog.show(activity, R.string.shared_budget_join, R.string.shared_budget_code_hint,
                                R.string.shared_budget_code_required, null, 0, 0, false, null,
                                form -> repository.join(form.name, new RepositoryCallback<Void>() {
                                    @Override
                                    public void onSuccess(Void result) {
                                        toast(R.string.group_joined);
                                    }

                                    @Override
                                    public void onError(Exception error) {
                                        toast(R.string.group_join_failed);
                                    }
                                }));
                    }
                })
                .show();
    }

    private void showActions(Group group) {
        String me = String.valueOf(SharedBudgetRepository.currentUid());
        boolean owner = group.isOwner(me);
        List<Integer> actions = new ArrayList<>(List.of(R.string.shared_budget_action_add_expense,
                R.string.group_action_settle, R.string.group_action_expenses, R.string.group_action_members,
                R.string.shared_budget_action_invite));
        if (owner) {
            actions.add(R.string.group_action_rename);
        }
        actions.add(owner ? R.string.group_action_delete : R.string.group_action_leave);
        String[] labels = new String[actions.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = activity.getString(actions.get(i));
        }
        new AlertDialog.Builder(activity)
                .setTitle(group.name)
                .setItems(labels, (dialog, which) -> {
                    int action = actions.get(which);
                    if (action == R.string.shared_budget_action_add_expense) {
                        showAddExpense(group, me);
                    } else if (action == R.string.group_action_settle) {
                        showSettle(group);
                    } else if (action == R.string.group_action_expenses) {
                        showExpenses(group, owner, me);
                    } else if (action == R.string.group_action_members) {
                        showMembers(group);
                    } else if (action == R.string.shared_budget_action_invite) {
                        invite(group.name, group.id);
                    } else if (action == R.string.group_action_rename) {
                        FormDialog.show(activity, R.string.group_action_rename, R.string.group_name_hint,
                                R.string.group_name_required, group.name, 0, 0, false, null,
                                form -> repository.rename(group, form.name,
                                        done(ignored -> toast(R.string.shared_budget_done))));
                    } else {
                        confirmRemove(group, owner, me);
                    }
                })
                .show();
    }

    /** Amount and note, who paid (you by default) and who shares it (everyone by default). */
    @SuppressLint("InflateParams") // FormDialog adds it to the form, which gives it its layout params
    private void showAddExpense(Group group, String me) {
        List<String> uids = new ArrayList<>(group.memberNames.keySet());
        List<String> names = new ArrayList<>(group.memberNames.values());
        View split = LayoutInflater.from(activity).inflate(R.layout.dialog_group_split, null);
        Spinner payer = split.findViewById(R.id.spGroupPayer);
        payer.setAdapter(new ArrayAdapter<>(activity, android.R.layout.simple_spinner_dropdown_item, names));
        payer.setSelection(Math.max(0, uids.indexOf(me)));
        // shortcut: the form does not scroll; fine for a trip of a dozen people, wrap it in a ScrollView beyond.
        LinearLayout boxes = split.findViewById(R.id.groupSplitMembers);
        List<CheckBox> checks = new ArrayList<>();
        for (String name : names) {
            CheckBox box = new CheckBox(activity);
            box.setText(name);
            box.setChecked(true);
            // Someone must share the spending: the last ticked box stays ticked.
            box.setOnCheckedChangeListener((view, checked) -> {
                if (!checked && checks.stream().noneMatch(CheckBox::isChecked)) {
                    view.setChecked(true);
                }
            });
            checks.add(box);
            boxes.addView(box);
        }
        FormDialog.show(activity, R.string.shared_budget_action_add_expense, 0, 0, null,
                R.string.shared_budget_amount_hint, 0, true, split, form -> {
                    List<String> splitUids = new ArrayList<>();
                    for (int i = 0; i < checks.size(); i++) {
                        if (checks.get(i).isChecked()) {
                            splitUids.add(uids.get(i));
                        }
                    }
                    repository.addExpense(group, form.amount, form.note.isEmpty() ? null : form.note,
                            uids.get(payer.getSelectedItemPosition()), splitUids,
                            done(ignored -> toast(R.string.shared_budget_expense_added)));
                });
    }

    /** The fewest payments that bring everyone to 0; tapping one records it as paid. */
    private void showSettle(Group group) {
        List<GroupMath.Transfer> transfers = GroupMath.settle(group.balances);
        if (transfers.isEmpty()) {
            message(group.name, activity.getString(R.string.group_settle_none));
            return;
        }
        String[] lines = new String[transfers.size()];
        for (int i = 0; i < lines.length; i++) {
            GroupMath.Transfer t = transfers.get(i);
            lines[i] = activity.getString(R.string.group_settle_line, group.nameOf(t.from), group.nameOf(t.to),
                    CurrencyFormatter.formatVND(t.amount));
        }
        new AlertDialog.Builder(activity)
                .setTitle(R.string.group_action_settle)
                .setItems(lines, (dialog, which) -> {
                    GroupMath.Transfer t = transfers.get(which);
                    new AlertDialog.Builder(activity)
                            .setMessage(activity.getString(R.string.group_settle_confirm, group.nameOf(t.from),
                                    group.nameOf(t.to), CurrencyFormatter.formatVND(t.amount)))
                            .setPositiveButton(R.string.group_settle_done, (d, w) ->
                                    repository.settle(group, t, done(ignored -> toast(R.string.group_settled))))
                            .setNegativeButton(R.string.action_cancel, null)
                            .show();
                })
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void showExpenses(Group group, boolean owner, String me) {
        repository.getExpenses(group, done(expenses -> {
            if (expenses.isEmpty()) {
                message(group.name, activity.getString(R.string.group_no_expenses));
                return;
            }
            String[] lines = new String[expenses.size()];
            for (int i = 0; i < lines.length; i++) {
                GroupExpense expense = expenses.get(i);
                String day = Instant.ofEpochMilli(expense.date).atZone(DateRanges.ZONE).format(DebtScreen.DAY);
                String amount = CurrencyFormatter.formatVND(expense.amountVnd);
                String line = expense.settlement
                        ? activity.getString(R.string.group_settlement_line, day, expense.paidByName,
                                group.nameOf(expense.splitUids.get(0)), amount)
                        : activity.getString(R.string.group_expense_line, day, expense.paidByName, amount,
                                expense.splitUids.size());
                lines[i] = expense.note == null ? line : line + "\n" + expense.note;
            }
            new AlertDialog.Builder(activity)
                    .setTitle(group.name)
                    .setItems(lines, (dialog, which) -> {
                        GroupExpense expense = expenses.get(which);
                        // Only the recorder or the owner may remove it (firestore.rules says the same).
                        if (owner || expense.byUid.equals(me)) {
                            confirmDeleteExpense(group, expense);
                        }
                    })
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        }));
    }

    private void confirmDeleteExpense(Group group, GroupExpense expense) {
        new AlertDialog.Builder(activity)
                .setMessage(activity.getString(R.string.shared_budget_expense_delete,
                        CurrencyFormatter.formatVND(expense.amountVnd)))
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        repository.deleteExpense(group, expense, done(ignored -> { })))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void showMembers(Group group) {
        StringBuilder lines = new StringBuilder();
        for (Map.Entry<String, String> member : group.memberNames.entrySet()) {
            if (lines.length() > 0) {
                lines.append('\n');
            }
            String name = group.isOwner(member.getKey())
                    ? activity.getString(R.string.shared_budget_owner_suffix, member.getValue())
                    : member.getValue();
            long balance = group.balanceOf(member.getKey());
            lines.append(balance > 0
                    ? activity.getString(R.string.group_balance_get, name, CurrencyFormatter.formatVND(balance))
                    : balance < 0
                    ? activity.getString(R.string.group_balance_owe, name, CurrencyFormatter.formatVND(-balance))
                    : activity.getString(R.string.group_balance_even, name));
        }
        message(activity.getString(R.string.group_action_members), lines);
    }

    private void confirmRemove(Group group, boolean owner, String me) {
        if (!owner && group.balanceOf(me) != 0) {
            message(group.name, activity.getString(R.string.group_leave_blocked));
            return;
        }
        new AlertDialog.Builder(activity)
                .setTitle(owner ? R.string.group_action_delete : R.string.group_action_leave)
                .setMessage(activity.getString(owner ? R.string.group_delete_message : R.string.group_leave_message,
                        group.name))
                .setPositiveButton(owner ? R.string.action_delete : R.string.shared_budget_leave, (dialog, which) -> {
                    if (owner) {
                        repository.delete(group, done(ignored -> { }));
                    } else {
                        repository.leave(group, done(ignored -> { }));
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** Opens the share sheet (Zalo, Messenger, Gmail, copy…) with the invite code. */
    private void invite(String name, String code) {
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, activity.getString(R.string.group_invite_text, name, code));
        activity.startActivity(Intent.createChooser(send, activity.getString(R.string.shared_budget_action_invite)));
    }

    private void message(CharSequence title, CharSequence text) {
        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(text)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private <T> RepositoryCallback<T> done(Consumer<T> onSuccess) {
        return FormDialog.done(activity, onSuccess);
    }

    private void toast(@StringRes int message) {
        Toast.makeText(activity.getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    private final class GroupAdapter extends ListAdapter<Group, GroupAdapter.Holder> {
        GroupAdapter() {
            super(new DiffUtil.ItemCallback<Group>() {
                @Override
                public boolean areItemsTheSame(@NonNull Group a, @NonNull Group b) {
                    return a.id.equals(b.id);
                }

                @Override
                public boolean areContentsTheSame(@NonNull Group a, @NonNull Group b) {
                    return a.name.equals(b.name) && a.memberNames.equals(b.memberNames)
                            && a.balances.equals(b.balances);
                }
            });
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Group group = getItem(position);
            long balance = group.balanceOf(String.valueOf(SharedBudgetRepository.currentUid()));
            holder.name.setText(group.name);
            holder.members.setText(activity.getResources().getQuantityString(R.plurals.group_members_count,
                    group.memberNames.size(), group.memberNames.size()));
            holder.balance.setText(balance > 0
                    ? activity.getString(R.string.group_you_get, CurrencyFormatter.formatVND(balance))
                    : balance < 0
                    ? activity.getString(R.string.group_you_owe, CurrencyFormatter.formatVND(-balance))
                    : activity.getString(R.string.group_even));
            holder.balance.setTextColor(ContextCompat.getColor(activity,
                    balance > 0 ? R.color.income : balance < 0 ? R.color.expense : R.color.on_surface_variant));
            holder.itemView.setOnClickListener(v -> showActions(group));
        }

        final class Holder extends RecyclerView.ViewHolder {
            final TextView name;
            final TextView members;
            final TextView balance;

            Holder(View view) {
                super(view);
                name = view.findViewById(R.id.tvGroupName);
                members = view.findViewById(R.id.tvGroupMembers);
                balance = view.findViewById(R.id.tvGroupBalance);
            }
        }
    }
}
