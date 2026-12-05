package com.example.expensemanager.ui.common;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.example.expensemanager.R;
import com.google.android.material.button.MaterialButton;

public class UiStateView extends LinearLayout {
    private final View progress;
    private final ImageView icon;
    private final TextView title;
    private final TextView message;
    private final MaterialButton retryButton;

    public UiStateView(Context context) {
        this(context, null);
    }

    public UiStateView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public UiStateView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setOrientation(VERTICAL);
        inflate(context, R.layout.view_ui_state, this);
        progress = findViewById(R.id.state_progress);
        icon = findViewById(R.id.state_icon);
        title = findViewById(R.id.state_title);
        message = findViewById(R.id.state_message);
        retryButton = findViewById(R.id.state_retry);
        showEmpty(context.getText(R.string.state_empty_title),
                context.getText(R.string.state_empty_message));
    }

    public void showLoading() {
        showLoading(getContext().getText(R.string.state_loading_message));
    }

    public void showLoading(CharSequence loadingMessage) {
        bind(getContext().getText(R.string.state_loading_title), loadingMessage,
                true, R.drawable.ic_empty, null);
    }

    public void showEmpty(CharSequence emptyTitle, CharSequence emptyMessage) {
        bind(emptyTitle, emptyMessage, false, R.drawable.ic_empty, null);
    }

    public void showError(@Nullable Runnable onRetry) {
        showError(getContext().getText(R.string.state_error_message), onRetry);
    }

    public void showError(CharSequence errorMessage, @Nullable Runnable onRetry) {
        bind(getContext().getText(R.string.state_error_title), errorMessage,
                false, R.drawable.ic_error, onRetry);
    }

    private void bind(CharSequence stateTitle, CharSequence stateMessage, boolean loading,
                      int iconRes, @Nullable Runnable onRetry) {
        progress.setVisibility(loading ? VISIBLE : GONE);
        icon.setVisibility(loading ? GONE : VISIBLE);
        icon.setImageResource(iconRes);
        title.setText(stateTitle);
        message.setText(stateMessage);
        boolean error = iconRes == R.drawable.ic_error && !loading;
        if (error) {
            icon.setBackgroundResource(R.drawable.background_error_icon);
            icon.setImageTintList(androidx.core.content.ContextCompat.getColorStateList(
                    getContext(), R.color.error));
        } else {
            icon.setBackgroundResource(R.drawable.background_state_icon);
            icon.setImageTintList(androidx.core.content.ContextCompat.getColorStateList(
                    getContext(), R.color.on_surface_variant));
        }
        retryButton.setVisibility(error ? VISIBLE : GONE);
        retryButton.setEnabled(onRetry != null);
        retryButton.setOnClickListener(onRetry == null ? null : view -> onRetry.run());
    }
}
