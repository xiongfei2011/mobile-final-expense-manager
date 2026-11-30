package com.example.expensemanager.data.model;

/**
 * The users table and sign-in come in a later issue. Until then every record belongs
 * to this one on-device user, so the userId columns are already filled correctly.
 */
public final class LocalUser {
    public static final String ID = "local-user";

    private LocalUser() {
    }
}
