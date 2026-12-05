package com.example.expensemanager.ui.common;

import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.IdRes;
import androidx.annotation.LayoutRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public final class SafeArea {
    private SafeArea() {
    }

    public static void setContentView(AppCompatActivity activity, @LayoutRes int layout, @IdRes int root) {
        EdgeToEdge.enable(activity);
        activity.setContentView(layout);
        View view = activity.findViewById(root);
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(view);
    }
}
