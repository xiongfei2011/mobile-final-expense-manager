package com.example.expensemanager.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.expensemanager.R;
import com.example.expensemanager.data.repository.RepositoryCallback;
import com.example.expensemanager.util.MoneyUtils;
import com.google.android.material.textfield.TextInputLayout;

import java.util.function.Consumer;

/** The quick name / amount / note dialog of the shared budget and group screens. */
public final class FormDialog {
    private FormDialog() {
    }

    /** What the form returns: the name or code field, the amount field and the note field. */
    public static final class Form {
        public final String name;
        public final long amount;
        public final String note;

        Form(String name, long amount, String note) {
            this.name = name;
            this.amount = amount;
            this.note = note;
        }
    }

    /**
     * A hint of 0 hides that field; {@code extra} goes under the fields. {@code onSubmit} runs only when
     * the shown fields are valid. Like the other screens' quick dialogs, it closes on rotation.
     */
    public static void show(AppCompatActivity activity, @StringRes int title, @StringRes int nameHint,
                            @StringRes int nameRequired, @Nullable String name, @StringRes int amountHint,
                            long amount, boolean withNote, @Nullable View extra, Consumer<Form> onSubmit) {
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
        if (extra != null) {
            ((ViewGroup) form).addView(extra);
        }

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
    public static <T> RepositoryCallback<T> done(AppCompatActivity activity, Consumer<T> onSuccess) {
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
}
