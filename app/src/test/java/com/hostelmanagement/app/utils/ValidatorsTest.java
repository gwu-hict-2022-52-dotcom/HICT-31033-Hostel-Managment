package com.hostelmanagement.app.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ValidatorsTest {

    @Test
    public void emailValidation() {
        assertTrue(Validators.isValidEmail("student@example.com"));
        assertTrue(Validators.isValidEmail("  a.b+tag@uni.ac.lk "));
        assertFalse(Validators.isValidEmail(""));
        assertFalse(Validators.isValidEmail(null));
        assertFalse(Validators.isValidEmail("no-at-sign.com"));
        assertFalse(Validators.isValidEmail("a@b"));
    }

    @Test
    public void passwordRules() {
        assertFalse(Validators.isPasswordLongEnough("abc1"));
        assertTrue(Validators.isPasswordLongEnough("abcdefg1"));
        assertFalse(Validators.isPasswordStrongEnough("abcdefgh"));
        assertFalse(Validators.isPasswordStrongEnough("12345678"));
        assertTrue(Validators.isPasswordStrongEnough("abcdefg1"));
        assertFalse(Validators.isPasswordStrongEnough(null));
    }

    @Test
    public void phoneIsOptionalButValidated() {
        assertTrue(Validators.isValidOptionalPhone(""));
        assertTrue(Validators.isValidOptionalPhone(null));
        assertTrue(Validators.isValidOptionalPhone("+94 77 123 4567"));
        assertTrue(Validators.isValidOptionalPhone("0771234567"));
        assertFalse(Validators.isValidOptionalPhone("12ab"));
        assertFalse(Validators.isValidOptionalPhone("123"));
        assertEquals("+94771234567", Validators.normalizePhone("+94 77-123 4567"));
    }

    @Test
    public void nameRules() {
        assertTrue(Validators.isValidName("Ann"));
        assertFalse(Validators.isValidName("A"));
        assertFalse(Validators.isValidName("   "));
        assertFalse(Validators.isValidName(null));
    }

    @Test
    public void roleDefaultsToStudentUnlessExactAdminClaim() {
        assertEquals(Role.ADMIN, Role.fromClaim("ADMIN"));
        assertEquals(Role.STUDENT, Role.fromClaim("admin"));
        assertEquals(Role.STUDENT, Role.fromClaim(null));
        assertEquals(Role.STUDENT, Role.fromClaim(Boolean.TRUE));
        assertEquals(Role.STUDENT, Role.fromClaim("STUDENT"));
    }
}
