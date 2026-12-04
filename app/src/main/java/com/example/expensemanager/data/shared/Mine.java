package com.example.expensemanager.data.shared;

import androidx.annotation.Nullable;

import java.util.List;

/** What a list of shared things shows: nobody signed in, an error, or the signed-in user's items. */
public final class Mine<T> {
    public final boolean signedIn;
    public final List<T> items;
    @Nullable
    public final Exception error;

    Mine(boolean signedIn, List<T> items, @Nullable Exception error) {
        this.signedIn = signedIn;
        this.items = items;
        this.error = error;
    }
}
