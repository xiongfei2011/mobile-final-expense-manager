package com.example.expensemanager.ui.chat;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.expensemanager.R;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;

/**
 * The spending assistant. Created once in MainActivity.onCreate; {@link #bind} runs each time its
 * layout is inflated and {@link #unbind} before it is removed.
 */
public class ChatScreen {
    private final AppCompatActivity activity;
    private final ChatViewModel viewModel;
    private final MessageAdapter adapter = new MessageAdapter();
    @Nullable
    private View root;

    public ChatScreen(AppCompatActivity activity) {
        this.activity = activity;
        viewModel = new ViewModelProvider(activity).get(ChatViewModel.class);
        viewModel.getMessages().observe(activity, list -> adapter.submitList(list, this::scrollToEnd));
    }

    public void bind(View screenRoot) {
        root = screenRoot;
        RecyclerView list = root.findViewById(R.id.rvChat);
        LinearLayoutManager layout = new LinearLayoutManager(activity);
        layout.setStackFromEnd(true);
        list.setLayoutManager(layout);
        list.setAdapter(adapter);

        EditText input = root.findViewById(R.id.chat_input);
        root.findViewById(R.id.chat_send).setOnClickListener(v -> send(input));
        input.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                send(input);
                return true;
            }
            return false;
        });
        ChipGroup suggestions = root.findViewById(R.id.chat_suggestions);
        for (String question : activity.getResources().getStringArray(R.array.chat_suggestions)) {
            Chip chip = new Chip(activity);
            chip.setText(question);
            chip.setOnClickListener(v -> viewModel.ask(question));
            suggestions.addView(chip);
        }
        scrollToEnd();
    }

    public void unbind() {
        if (root != null) {
            // The adapter outlives the layout, so it must not keep the removed list alive.
            ((RecyclerView) root.findViewById(R.id.rvChat)).setAdapter(null);
            root = null;
        }
    }

    private void send(EditText input) {
        String question = input.getText().toString().trim();
        if (!question.isEmpty()) {
            viewModel.ask(question);
            input.setText(null);
        }
    }

    private void scrollToEnd() {
        if (root != null && adapter.getItemCount() > 0) {
            ((RecyclerView) root.findViewById(R.id.rvChat)).scrollToPosition(adapter.getItemCount() - 1);
        }
    }

    private static final class MessageAdapter extends ListAdapter<ChatViewModel.Message, MessageAdapter.Holder> {
        MessageAdapter() {
            // Messages are only ever appended, never changed.
            super(new DiffUtil.ItemCallback<ChatViewModel.Message>() {
                @Override
                public boolean areItemsTheSame(@NonNull ChatViewModel.Message a, @NonNull ChatViewModel.Message b) {
                    return a == b;
                }

                @Override
                public boolean areContentsTheSame(@NonNull ChatViewModel.Message a, @NonNull ChatViewModel.Message b) {
                    return true;
                }
            });
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            ChatViewModel.Message message = getItem(position);
            holder.text.setText(message.text);
            ((FrameLayout.LayoutParams) holder.bubble.getLayoutParams()).gravity =
                    message.fromUser ? Gravity.END : Gravity.START;
            // The user's questions in the accent colour, like a messaging app; answers stay on the card colour.
            if (message.fromUser) {
                holder.bubble.setCardBackgroundColor(MaterialColors.getColor(holder.bubble,
                        androidx.appcompat.R.attr.colorPrimary));
                holder.text.setTextColor(MaterialColors.getColor(holder.text,
                        com.google.android.material.R.attr.colorOnPrimary));
            } else {
                holder.bubble.setCardBackgroundColor(MaterialColors.getColor(holder.bubble,
                        com.google.android.material.R.attr.colorSurfaceContainer));
                holder.text.setTextColor(MaterialColors.getColor(holder.text,
                        com.google.android.material.R.attr.colorOnSurface));
            }
        }

        static final class Holder extends RecyclerView.ViewHolder {
            final MaterialCardView bubble;
            final TextView text;

            Holder(@NonNull View itemView) {
                super(itemView);
                bubble = itemView.findViewById(R.id.chat_bubble);
                text = itemView.findViewById(R.id.chat_text);
            }
        }
    }
}
