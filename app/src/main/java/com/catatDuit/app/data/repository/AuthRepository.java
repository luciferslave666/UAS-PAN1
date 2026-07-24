package com.catatDuit.app.data.repository;

import android.content.Context;

import com.catatDuit.app.data.local.session.SessionManager;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AuthRepository {

    public interface AuthCallback {
        void onSuccess(String userId, String email);
        void onError(String errorMessage);
    }

    private FirebaseAuth mAuth;
    private final SessionManager sessionManager;
    private boolean isFirebaseAvailable = false;

    private final Context context;

    public AuthRepository(Context context) {
        this.context = context.getApplicationContext();
        sessionManager = new SessionManager(context);
        try {
            if (!FirebaseApp.getApps(context).isEmpty()) {
                mAuth = FirebaseAuth.getInstance();
                isFirebaseAvailable = true;
            }
        } catch (Exception e) {
            isFirebaseAvailable = false;
        }
    }

    public boolean isLoggedIn() {
        return (isFirebaseAvailable && mAuth != null && mAuth.getCurrentUser() != null) || sessionManager.isLoggedIn();
    }

    public String getCurrentUserId() {
        return (isFirebaseAvailable && mAuth != null && mAuth.getCurrentUser() != null) ? mAuth.getCurrentUser().getUid() : sessionManager.getUserId();
    }

    public String getCurrentUserEmail() {
        return (isFirebaseAvailable && mAuth != null && mAuth.getCurrentUser() != null) ? mAuth.getCurrentUser().getEmail() : sessionManager.getUserEmail();
    }

    public String getDisplayName() {
        return sessionManager.getDisplayName();
    }

    public void setDisplayName(String name) {
        sessionManager.setDisplayName(name);
    }

    public String getProfilePhotoUri() {
        return sessionManager.getProfilePhotoUri();
    }

    public void setProfilePhotoUri(String photoUri) {
        sessionManager.setProfilePhotoUri(photoUri);
    }

    public boolean isPinEnabled() {
        return sessionManager.isPinEnabled();
    }

    public void setPinEnabled(boolean enabled) {
        sessionManager.setPinEnabled(enabled);
    }

    public String getPinCode() {
        return sessionManager.getPinCode();
    }

    public void setPinCode(String pin) {
        sessionManager.setPinCode(pin);
    }

    public boolean verifyPin(String inputPin) {
        return sessionManager.verifyPin(inputPin);
    }

    public void setSessionUnlocked() {
        sessionManager.setSessionUnlocked();
    }

    public boolean isSessionUnlocked() {
        return sessionManager.isSessionUnlocked();
    }

    public void lockSession() {
        sessionManager.lockSession();
    }

    public int getPinWrongAttempts() {
        return sessionManager.getPinWrongAttempts();
    }

    public void setPinWrongAttempts(int count) {
        sessionManager.setPinWrongAttempts(count);
    }

    public long getPinCooldownUntil() {
        return sessionManager.getPinCooldownUntil();
    }

    public void setPinCooldownUntil(long millis) {
        sessionManager.setPinCooldownUntil(millis);
    }

    public void resetPinSecurityState() {
        sessionManager.resetPinSecurityState();
    }

    public void login(String email, String password, AuthCallback callback) {
        if (email == null || email.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            callback.onError("Email dan password tidak boleh kosong");
            return;
        }

        if (isFirebaseAvailable && mAuth != null) {
            mAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            sessionManager.createSession(user.getUid(), user.getEmail());
                            callback.onSuccess(user.getUid(), user.getEmail());
                        } else {
                            String errorMsg = task.getException() != null ?
                                    task.getException().getLocalizedMessage() : "Gagal login";
                            callback.onError(errorMsg);
                        }
                    });
        } else {
            String localUserId = "user_" + Math.abs(email.hashCode());
            sessionManager.createSession(localUserId, email);
            callback.onSuccess(localUserId, email);
        }
    }

    public void register(String name, String email, String password, AuthCallback callback) {
        if (email == null || email.trim().isEmpty() || password == null || password.length() < 6) {
            callback.onError("Password minimal 6 karakter");
            return;
        }

        if (isFirebaseAvailable && mAuth != null) {
            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            sessionManager.createSession(user.getUid(), user.getEmail());
                            if (name != null && !name.trim().isEmpty()) {
                                sessionManager.setDisplayName(name.trim());
                                com.google.firebase.auth.UserProfileChangeRequest profileUpdates =
                                        new com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                                .setDisplayName(name.trim())
                                                .build();
                                user.updateProfile(profileUpdates);
                                com.catatDuit.app.data.sync.CloudSyncManager.pushUserProfile(
                                        context, user.getUid(), name.trim(), ""
                                );
                            }
                            callback.onSuccess(user.getUid(), user.getEmail());
                        } else {
                            String errorMsg = task.getException() != null ?
                                    task.getException().getLocalizedMessage() : "Gagal mendaftar";
                            callback.onError(errorMsg);
                        }
                    });
        } else {
            String localUserId = "user_" + Math.abs(email.hashCode());
            sessionManager.createSession(localUserId, email);
            if (name != null && !name.trim().isEmpty()) {
                sessionManager.setDisplayName(name.trim());
            }
            callback.onSuccess(localUserId, email);
        }
    }

    public void firebaseSignInWithGoogle(String idToken, AuthCallback callback) {
        if (isFirebaseAvailable && mAuth != null) {
            com.google.firebase.auth.AuthCredential credential =
                    com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null);
            mAuth.signInWithCredential(credential)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            sessionManager.createSession(user.getUid(), user.getEmail());

                            // Simpan displayName dan photoUrl dari Google
                            String displayName = user.getDisplayName();
                            if (displayName != null && !displayName.trim().isEmpty()) {
                                sessionManager.setDisplayName(displayName);
                            }
                            android.net.Uri photoUrl = user.getPhotoUrl();
                            if (photoUrl != null) {
                                sessionManager.setProfilePhotoUri(photoUrl.toString());
                            }

                            // Push initial profile ke Firestore
                            com.catatDuit.app.data.sync.CloudSyncManager.pushUserProfile(
                                    context, user.getUid(),
                                    displayName != null ? displayName : "",
                                    photoUrl != null ? photoUrl.toString() : "");

                            callback.onSuccess(user.getUid(), user.getEmail());
                        } else {
                            String errorMsg = task.getException() != null ?
                                    task.getException().getLocalizedMessage() : "Gagal masuk dengan Google";
                            callback.onError(errorMsg);
                        }
                    });
        } else {
            sessionManager.createSession("google_user_local", "google_user@example.com");
            callback.onSuccess("google_user_local", "google_user@example.com");
        }
    }

    public void logout() {
        if (isFirebaseAvailable && mAuth != null) {
            mAuth.signOut();
        }
        sessionManager.clearSession();
    }
}
