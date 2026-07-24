package com.catatDuit.app.data.local.session;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME = "CatatDuitSession";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_USER_EMAIL = "userEmail";
    private static final String KEY_DISPLAY_NAME = "displayName";
    private static final String KEY_PROFILE_PHOTO_URI = "profilePhotoUri";
    private static final String KEY_PIN_ENABLED = "pinEnabled";
    private static final String KEY_PIN_CODE = "pinCode";
    // FIX: Tambah konstanta untuk raw string key yang sebelumnya hardcode
    private static final String KEY_MONTHLY_BUDGET = "monthlyBudget";
    private static final String KEY_DAILY_REMINDER = "dailyReminderEnabled";
    private static final String KEY_REMINDER_HOUR = "reminderHour";
    private static final String KEY_REMINDER_MINUTE = "reminderMinute";
    private static final String KEY_BUDGET_ALERT = "budgetAlertEnabled";
    private static final String KEY_LAST_UNLOCK_TIME = "lastUnlockTime";
    private static final String KEY_PIN_SALT = "pinSalt";
    private static final String KEY_WRONG_ATTEMPTS = "pinWrongAttempts";
    private static final String KEY_COOLDOWN_UNTIL = "pinCooldownUntil";

    private final SharedPreferences pref;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        pref = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();
    }

    public void createSession(String userId, String userEmail) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_USER_ID, userId);
        editor.putString(KEY_USER_EMAIL, userEmail);
        editor.apply();
    }

    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public String getUserId() {
        return pref.getString(KEY_USER_ID, "default_user");
    }

    public String getUserEmail() {
        return pref.getString(KEY_USER_EMAIL, "");
    }

    public String getDisplayName() {
        String name = pref.getString(KEY_DISPLAY_NAME, "");
        if (name == null || name.trim().isEmpty()) {
            String email = getUserEmail();
            if (email != null && email.contains("@")) {
                String prefix = email.substring(0, email.indexOf('@'));
                // FIX: cegah crash jika prefix kosong (email dimulai dengan '@')
                if (!prefix.isEmpty()) {
                    return prefix.substring(0, 1).toUpperCase() + prefix.substring(1);
                }
            }
            return "Pengguna";
        }
        return name;
    }

    public void setDisplayName(String name) {
        editor.putString(KEY_DISPLAY_NAME, name);
        editor.apply();
    }

    public String getProfilePhotoUri() {
        return pref.getString(KEY_PROFILE_PHOTO_URI, "");
    }

    public void setProfilePhotoUri(String photoUri) {
        editor.putString(KEY_PROFILE_PHOTO_URI, photoUri);
        editor.apply();
    }

    public boolean isPinEnabled() {
        return pref.getBoolean(KEY_PIN_ENABLED, false);
    }

    public void setPinEnabled(boolean enabled) {
        editor.putBoolean(KEY_PIN_ENABLED, enabled);
        editor.apply();
    }

    public String getPinCode() {
        return pref.getString(KEY_PIN_CODE, "");
    }

    public void setPinCode(String pin) {
        // Simpan salt + SHA-256(pin + salt), bukan plain text atau hash tanpa salt
        if (pin == null || pin.isEmpty()) {
            editor.putString(KEY_PIN_CODE, "");
            editor.remove(KEY_PIN_SALT);
            editor.apply();
            return;
        }
        String salt = generateSalt();
        String hash = hashPinSalted(pin, salt);
        editor.putString(KEY_PIN_SALT, salt);
        editor.putString(KEY_PIN_CODE, hash);
        editor.apply();
    }

    private static String generateSalt() {
        java.security.SecureRandom sr = new java.security.SecureRandom();
        byte[] saltBytes = new byte[16];
        sr.nextBytes(saltBytes);
        StringBuilder sb = new StringBuilder(32);
        for (byte b : saltBytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    public boolean verifyPin(String pin) {
        String stored = pref.getString(KEY_PIN_CODE, "");
        String salt = pref.getString(KEY_PIN_SALT, "");
        if (stored.isEmpty() || salt.isEmpty()) return false;
        return stored.equals(hashPinSalted(pin, salt));
    }

    private static String hashPinSalted(String pin, String salt) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest((salt + pin).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            return pin;
        }
    }

    public void setSessionUnlocked() {
        editor.putLong(KEY_LAST_UNLOCK_TIME, System.currentTimeMillis());
        editor.apply();
    }

    public boolean isSessionUnlocked() {
        long last = pref.getLong(KEY_LAST_UNLOCK_TIME, 0);
        // Sesi terbuka selama 5 menit (300.000 ms) dari interaksi terakhir
        return (System.currentTimeMillis() - last) < 300000;
    }

    public void lockSession() {
        editor.putLong(KEY_LAST_UNLOCK_TIME, 0);
        editor.apply();
    }

    public int getPinWrongAttempts() {
        return pref.getInt(KEY_WRONG_ATTEMPTS, 0);
    }

    public void setPinWrongAttempts(int count) {
        editor.putInt(KEY_WRONG_ATTEMPTS, count);
        editor.apply();
    }

    public long getPinCooldownUntil() {
        return pref.getLong(KEY_COOLDOWN_UNTIL, 0);
    }

    public void setPinCooldownUntil(long millis) {
        editor.putLong(KEY_COOLDOWN_UNTIL, millis);
        editor.apply();
    }

    public void resetPinSecurityState() {
        editor.putInt(KEY_WRONG_ATTEMPTS, 0);
        editor.putLong(KEY_COOLDOWN_UNTIL, 0);
        editor.apply();
    }

    public double getMonthlyBudget() {
        return Double.longBitsToDouble(pref.getLong(KEY_MONTHLY_BUDGET, Double.doubleToLongBits(5000000.0)));
    }

    public void setMonthlyBudget(double budget) {
        editor.putLong(KEY_MONTHLY_BUDGET, Double.doubleToLongBits(budget));
        editor.apply();
    }

    public boolean isDailyReminderEnabled() {
        return pref.getBoolean(KEY_DAILY_REMINDER, true);
    }

    public void setDailyReminderEnabled(boolean enabled) {
        editor.putBoolean(KEY_DAILY_REMINDER, enabled);
        editor.apply();
    }

    public int getReminderHour() {
        return pref.getInt(KEY_REMINDER_HOUR, 20);
    }

    public int getReminderMinute() {
        return pref.getInt(KEY_REMINDER_MINUTE, 0);
    }

    public void setReminderTime(int hour, int minute) {
        editor.putInt(KEY_REMINDER_HOUR, hour);
        editor.putInt(KEY_REMINDER_MINUTE, minute);
        editor.apply();
    }

    public boolean isBudgetAlertEnabled() {
        return pref.getBoolean(KEY_BUDGET_ALERT, true);
    }

    public void setBudgetAlertEnabled(boolean enabled) {
        editor.putBoolean(KEY_BUDGET_ALERT, enabled);
        editor.apply();
    }

    public void clearSession() {
        editor.clear();
        editor.apply();
    }
}
