package com.catatDuit.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Log;

import com.catatDuit.app.R;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class CloudinaryHelper {

    private static final String TAG = "CloudinaryHelper";
    private static boolean isInitialized = false;

    public interface UploadListener {
        void onSuccess(String imageUrl);
        void onError(String error);
    }

    public static synchronized void init(Context context) {
        if (isInitialized) return;

        try {
            String cloudName = context.getString(R.string.cloudinary_cloud_name);
            if (cloudName.equals("YOUR_CLOUDINARY_CLOUD_NAME_HERE") || cloudName.trim().isEmpty()) {
                return;
            }

            Map<String, String> config = new HashMap<>();
            config.put("cloud_name", cloudName.trim());
            config.put("secure", "true");
            MediaManager.init(context.getApplicationContext(), config);
            isInitialized = true;
        } catch (IllegalStateException e) {
            isInitialized = true;
        } catch (Exception e) {
            Log.e(TAG, "MediaManager init error: " + e.getMessage());
            isInitialized = true;
        }
    }

    public static void uploadProfileImage(Context context, Uri imageUri, UploadListener listener) {
        init(context);

        if (!isInitialized) {
            listener.onError("Cloudinary belum dikonfigurasi di strings.xml");
            return;
        }

        String configuredPreset = context.getString(R.string.cloudinary_upload_preset);
        if (configuredPreset == null || configuredPreset.trim().isEmpty()) {
            configuredPreset = "catatduit";
        }
        final String finalPreset = configuredPreset.trim();

        File tempFile = compressUriToTempFile(context, imageUri, 800);
        String uploadTarget = tempFile != null ? tempFile.getAbsolutePath() : imageUri.toString();
        String finalTempPath = tempFile != null ? tempFile.getAbsolutePath() : null;

        performUnsignedUpload(uploadTarget, finalTempPath, finalPreset, new UploadListener() {
            @Override
            public void onSuccess(String imageUrl) {
                listener.onSuccess(imageUrl);
            }

            @Override
            public void onError(String firstError) {
                // Fallback otomatis ke default preset "ml_default" jika preset kustom belum diset di Dashboard Cloudinary
                if (!"ml_default".equalsIgnoreCase(finalPreset)) {
                    Log.d(TAG, "Fallback to ml_default preset due to error: " + firstError);
                    performUnsignedUpload(uploadTarget, finalTempPath, "ml_default", listener);
                } else {
                    deleteTempFile(finalTempPath);
                    listener.onError(firstError);
                }
            }
        });
    }

    private static void performUnsignedUpload(String uploadTarget, String finalTempPath, String preset, UploadListener listener) {
        try {
            MediaManager.get().upload(uploadTarget)
                    .unsigned(preset)
                    .callback(new UploadCallback() {
                        @Override
                        public void onStart(String requestId) {
                            Log.d(TAG, "Cloudinary upload started: " + requestId);
                        }

                        @Override
                        public void onProgress(String requestId, long bytes, long totalBytes) {}

                        @Override
                        public void onSuccess(String requestId, Map resultData) {
                            deleteTempFile(finalTempPath);
                            if (resultData != null && resultData.containsKey("secure_url")) {
                                String imageUrl = (String) resultData.get("secure_url");
                                Log.d(TAG, "Cloudinary upload success: " + imageUrl);
                                listener.onSuccess(imageUrl);
                            } else {
                                listener.onError("Gagal mendapatkan URL Cloudinary");
                            }
                        }

                        @Override
                        public void onError(String requestId, ErrorInfo error) {
                            String errorMsg = error != null ? error.getDescription() : "Gagal mengunggah foto";
                            Log.e(TAG, "Cloudinary upload error (" + preset + "): " + errorMsg);
                            listener.onError(errorMsg);
                        }

                        @Override
                        public void onReschedule(String requestId, ErrorInfo error) {}
                    })
                    .dispatch();
        } catch (Exception e) {
            deleteTempFile(finalTempPath);
            Log.e(TAG, "Exception during upload dispatch: " + e.getMessage());
            listener.onError("Cloudinary Error: " + e.getMessage());
        }
    }

    // uploadReceiptImage() dihapus karena tidak pernah dipanggil di codebase

    private static File compressUriToTempFile(Context context, Uri uri, int maxDimension) {
        try {
            InputStream input = context.getContentResolver().openInputStream(uri);
            if (input == null) return null;

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(input, null, options);
            input.close();

            int srcWidth = options.outWidth;
            int srcHeight = options.outHeight;
            if (srcWidth <= 0 || srcHeight <= 0) return null;

            int sampleSize = 1;
            while (srcWidth / sampleSize > maxDimension || srcHeight / sampleSize > maxDimension) {
                sampleSize *= 2;
            }

            BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
            decodeOptions.inSampleSize = sampleSize;

            input = context.getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(input, null, decodeOptions);
            if (input != null) input.close();

            if (bitmap == null) return null;

            File tempFile = File.createTempFile("compressed_profile_", ".jpg", context.getCacheDir());
            FileOutputStream out = new FileOutputStream(tempFile);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out);
            out.flush();
            out.close();
            bitmap.recycle();

            return tempFile;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private static void deleteTempFile(String filePath) {
        if (filePath != null) {
            try {
                File file = new File(filePath);
                if (file.exists()) {
                    file.delete();
                }
            } catch (Exception ignored) {}
        }
    }
}
