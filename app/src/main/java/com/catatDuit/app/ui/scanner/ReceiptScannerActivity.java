package com.catatDuit.app.ui.scanner;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.Image;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.catatDuit.app.R;
import com.catatDuit.app.utils.ReceiptParserUtils;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReceiptScannerActivity extends AppCompatActivity {

    public static final String EXTRA_AMOUNT = "extra_amount";
    public static final String EXTRA_MERCHANT = "extra_merchant";
    public static final String EXTRA_CATEGORY = "extra_category";

    private static final int CAMERA_PERMISSION_CODE = 1001;

    private PreviewView previewView;
    private ImageButton btnBack;
    private LinearLayout layoutProcessing;
    private ImageCapture imageCapture;
    private Camera camera;
    private ExecutorService cameraExecutor;
    private boolean isFlashOn = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receipt_scanner);

        previewView = findViewById(R.id.preview_view);
        btnBack = findViewById(R.id.btn_back);
        layoutProcessing = findViewById(R.id.layout_processing);

        cameraExecutor = Executors.newSingleThreadExecutor();

        btnBack.setOnClickListener(v -> finish());
        findViewById(R.id.btn_flash_bottom).setOnClickListener(v -> toggleFlash());
        findViewById(R.id.btn_capture).setOnClickListener(v -> captureImage());
        findViewById(R.id.btn_gallery).setOnClickListener(v -> openGallery());

        if (checkCameraPermission()) {
            startCamera();
        } else {
            requestCameraPermission();
        }
    }

    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                com.catatDuit.app.utils.CustomToast.showError(this, "Izin kamera diperlukan untuk fitur scan struk");
                finish();
            }
        }
    }

    private final androidx.activity.result.ActivityResultLauncher<Intent> galleryLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                    processGalleryImage(result.getData().getData());
                }
            });

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build();

                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();
                camera = cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);

            } catch (ExecutionException | InterruptedException e) {
                com.catatDuit.app.utils.CustomToast.showError(this, "Gagal memulai kamera: " + e.getLocalizedMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void toggleFlash() {
        if (camera != null && camera.getCameraInfo().hasFlashUnit()) {
            isFlashOn = !isFlashOn;
            camera.getCameraControl().enableTorch(isFlashOn);
        }
    }

    private void captureImage() {
        if (imageCapture == null) return;

        layoutProcessing.setVisibility(View.VISIBLE);

        imageCapture.takePicture(cameraExecutor, new ImageCapture.OnImageCapturedCallback() {
            @Override
            public void onCaptureSuccess(@NonNull ImageProxy imageProxy) {
                processImageWithMlKit(imageProxy);
            }

            @Override
            public void onError(@NonNull ImageCaptureException exception) {
                runOnUiThread(() -> {
                    layoutProcessing.setVisibility(View.GONE);
                    com.catatDuit.app.utils.CustomToast.showError(ReceiptScannerActivity.this, "Gagal mengambil gambar: " + exception.getLocalizedMessage());
                });
            }
        });
    }

    @SuppressLint("UnsafeOptInUsageError")
    private void processImageWithMlKit(ImageProxy imageProxy) {
        Image mediaImage = imageProxy.getImage();
        if (mediaImage == null) {
            imageProxy.close();
            runOnUiThread(() -> layoutProcessing.setVisibility(View.GONE));
            return;
        }

        InputImage image = InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        recognizer.process(image)
                .addOnSuccessListener(visionText -> {
                    imageProxy.close();
                    ReceiptParserUtils.ReceiptResult result = ReceiptParserUtils.parseReceiptText(visionText);
                    runOnUiThread(() -> {
                        layoutProcessing.setVisibility(View.GONE);
                        returnResult(result);
                    });
                })
                .addOnFailureListener(e -> {
                    imageProxy.close();
                    runOnUiThread(() -> {
                        layoutProcessing.setVisibility(View.GONE);
                        com.catatDuit.app.utils.CustomToast.showError(ReceiptScannerActivity.this, "Gagal membaca teks struk: " + e.getLocalizedMessage());
                    });
                });
    }

    private void processGalleryImage(android.net.Uri uri) {
        layoutProcessing.setVisibility(View.VISIBLE);
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

            recognizer.process(image)
                    .addOnSuccessListener(visionText -> {
                        ReceiptParserUtils.ReceiptResult result = ReceiptParserUtils.parseReceiptText(visionText);
                        runOnUiThread(() -> {
                            layoutProcessing.setVisibility(View.GONE);
                            returnResult(result);
                        });
                    })
                    .addOnFailureListener(e -> {
                        runOnUiThread(() -> {
                            layoutProcessing.setVisibility(View.GONE);
                            com.catatDuit.app.utils.CustomToast.showError(ReceiptScannerActivity.this, "Gagal membaca teks dari galeri: " + e.getLocalizedMessage());
                        });
                    });
        } catch (java.io.IOException e) {
            layoutProcessing.setVisibility(View.GONE);
            com.catatDuit.app.utils.CustomToast.showError(this, "Gagal memuat gambar galeri");
        }
    }

    private void returnResult(ReceiptParserUtils.ReceiptResult result) {
        Intent resultIntent = new Intent();
        resultIntent.putExtra(EXTRA_AMOUNT, result.amount);
        resultIntent.putExtra(EXTRA_MERCHANT, result.merchantName);
        resultIntent.putExtra(EXTRA_CATEGORY, result.category);
        setResult(RESULT_OK, resultIntent);
        com.catatDuit.app.utils.CustomToast.showSuccess(this, "Struk terdeteksi: Nominal Rp " + (long) result.amount);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
    }
}
