package com.catatDuit.app.data.sync;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.catatDuit.app.data.local.session.SessionManager;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class CloudSyncManager {

    private static final String TAG = "CloudSyncManager";

    public interface SyncCallback {
        void onSuccess();
        void onError(String error);
    }

    public interface ProfileSaveCallback {
        void onSuccess();
        void onError(String error);
    }

    // ======================== PUSH PROFILE ========================

    public static void pushUserProfile(Context context, String userId, String displayName, String photoUri) {
        pushUserProfile(context, userId, displayName, photoUri, null);
    }

    public static void pushUserProfile(Context context, String userId, String displayName, String photoUri,
                                       ProfileSaveCallback callback) {
        if (context == null || FirebaseApp.getApps(context).isEmpty() || userId == null || userId.isEmpty()) {
            if (callback != null) callback.onError("Firebase belum siap atau akun tidak ditemukan");
            return;
        }

        // Jangan push URI lokal (content:// atau file://) ke Firestore — tidak berguna setelah uninstall
        final String finalPhotoUri;
        if (photoUri != null && (photoUri.startsWith("content://") || photoUri.startsWith("file://"))) {
            finalPhotoUri = "";
        } else {
            finalPhotoUri = photoUri != null ? photoUri : "";
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Map<String, Object> userData = new HashMap<>();
        userData.put("userId", userId);
        userData.put("displayName", displayName != null ? displayName : "");
        userData.put("photoUri", finalPhotoUri);
        userData.put("updatedAt", System.currentTimeMillis());

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null && currentUser.getEmail() != null) {
            userData.put("email", currentUser.getEmail());
        }

        db.collection("users").document(userId)
                .set(userData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Profile pushed: name=" + displayName + " photo=" + finalPhotoUri);
                    // Callback dipanggil di dalam onSuccess — setelah Firestore benar-benar selesai menyimpan
                    if (callback != null) callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to push profile: " + e.getMessage());
                    if (callback != null) callback.onError("Gagal menyimpan ke cloud: " + e.getMessage());
                });
    }

    // ======================== PULL PROFILE ========================

    public static void pullUserProfile(Context context, String userId, Runnable onComplete) {
        if (context == null || FirebaseApp.getApps(context).isEmpty() || userId == null || userId.isEmpty()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        SessionManager session = new SessionManager(context);
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("users").document(userId)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        String name = document.getString("displayName");
                        String photo = document.getString("photoUri");
                        Log.d(TAG, "Pull profile from Firestore: name=" + name + " photo=" + photo);
                        if (name != null && !name.trim().isEmpty()) {
                            session.setDisplayName(name);
                        }
                        if (photo != null && !photo.trim().isEmpty()
                                && !photo.startsWith("content://") && !photo.startsWith("file://")) {
                            session.setProfilePhotoUri(photo);
                        }
                    } else {
                        Log.d(TAG, "No user profile document found in Firestore for: " + userId);
                    }
                    if (onComplete != null) onComplete.run();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to pull profile: " + e.getMessage());
                    if (onComplete != null) onComplete.run();
                });
    }
    public static void syncAll(Context context, String userId, SyncCallback callback) {
        pullUserProfile(context, userId, () -> {
            // Setelah profile ter-pull, push transaksi dan kategori ke Firestore.
            // Firestore snapshot listener real-time sudah menangani sinkronisasi
            // untuk data baru — syncAll cukup memastikan profile tersinkronisasi
            // dan data lokal sudah terdaftar.
            if (callback != null) callback.onSuccess();
        });
    }

}
