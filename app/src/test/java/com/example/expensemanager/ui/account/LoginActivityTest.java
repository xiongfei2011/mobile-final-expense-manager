package com.example.expensemanager.ui.account;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class LoginActivityTest {
    @Test
    public void vietnameseNumbersBecomeE164() {
        assertEquals("+84912345678", LoginActivity.toE164("0912 345 678"));
        assertEquals("+84912345678", LoginActivity.toE164("0912.345.678"));
        assertEquals("+84912345678", LoginActivity.toE164("84912345678"));
        assertEquals("+84912345678", LoginActivity.toE164("+84 912-345-678"));
        assertEquals("The 0 after +84 is dropped", "+84912345678", LoginActivity.toE164("+84 0912 345 678"));
        assertEquals("Other countries keep their code", "+12025550123", LoginActivity.toE164("+1 (202) 555-0123"));
    }

    @Test
    public void anythingElseIsRejected() {
        assertNull(LoginActivity.toE164(""));
        assertNull(LoginActivity.toE164("0"));
        assertNull("No country code", LoginActivity.toE164("912345678"));
        assertNull(LoginActivity.toE164("0912abc678"));
        assertNull("Too long", LoginActivity.toE164("+8491234567890123"));
    }
}
