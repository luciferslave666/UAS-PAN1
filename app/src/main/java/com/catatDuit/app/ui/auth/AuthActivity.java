package com.catatDuit.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.catatDuit.app.MainActivity;
import com.catatDuit.app.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class AuthActivity extends AppCompatActivity {

    private AuthViewModel authViewModel;
    private com.google.android.material.textfield.TextInputLayout tilName;
    private TextInputEditText etName, etEmail, etPassword;
    private MaterialButton btnSubmit;
    private TextView tvFormHeader, tvFormSubtext, tvToggleMode;
    private ProgressBar progressBar;

    private boolean isLoginMode = true;
    private androidx.activity.result.ActivityResultLauncher<Intent> googleSignInLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        if (authViewModel.isLoggedIn()) {
            navigateToMain();
            return;
        }

        setContentView(R.layout.activity_auth);

        tilName = findViewById(R.id.til_name);
        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnSubmit = findViewById(R.id.btn_submit);
        tvFormHeader = findViewById(R.id.tv_form_header);
        tvFormSubtext = findViewById(R.id.tv_form_subtext);
        tvToggleMode = findViewById(R.id.tv_toggle_mode);
        progressBar = findViewById(R.id.progress_bar);

        // Configure Google Sign-In Options
        com.google.android.gms.auth.api.signin.GoogleSignInOptions gso =
                new com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(
                        com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
                        .requestIdToken(getString(R.string.default_web_client_id))
                        .requestEmail()
                        .build();

        com.google.android.gms.auth.api.signin.GoogleSignInClient mGoogleSignInClient =
                com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(this, gso);

        googleSignInLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        com.google.android.gms.tasks.Task<com.google.android.gms.auth.api.signin.GoogleSignInAccount> task =
                                com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                        try {
                            com.google.android.gms.auth.api.signin.GoogleSignInAccount account =
                                    task.getResult(com.google.android.gms.common.api.ApiException.class);
                            if (account != null && account.getIdToken() != null) {
                                authViewModel.loginWithGoogle(account.getIdToken());
                            } else {
                                com.catatDuit.app.utils.CustomToast.showError(this, "Gagal mendapatkan token Google");
                            }
                        } catch (com.google.android.gms.common.api.ApiException e) {
                            com.catatDuit.app.utils.CustomToast.showError(this, "Google Sign-In gagal: " + e.getMessage());
                        }
                    }
                }
        );

        findViewById(R.id.btn_google_signin).setOnClickListener(v -> {
            Intent signInIntent = mGoogleSignInClient.getSignInIntent();
            googleSignInLauncher.launch(signInIntent);
        });

        updateUiMode();

        tvToggleMode.setOnClickListener(v -> {
            isLoginMode = !isLoginMode;
            updateUiMode();
        });

        btnSubmit.setOnClickListener(v -> handleAuthAction());

        observeViewModel();
    }

    private void updateUiMode() {
        if (isLoginMode) {
            tvFormHeader.setText("MASUK AKUN");
            tvFormSubtext.setText("Silakan masuk untuk mengelola keuangan Anda");
            btnSubmit.setText("Masuk");
            tvToggleMode.setText("Belum punya akun? Daftar di sini");
            if (tilName != null) tilName.setVisibility(View.GONE);
        } else {
            tvFormHeader.setText("DAFTAR AKUN BARU");
            tvFormSubtext.setText("Buat akun baru untuk mulai pencatatan transaksi");
            btnSubmit.setText("Daftar");
            tvToggleMode.setText("Sudah punya akun? Masuk di sini");
            if (tilName != null) tilName.setVisibility(View.VISIBLE);
        }
    }

    private void handleAuthAction() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";
        String name = etName != null && etName.getText() != null ? etName.getText().toString().trim() : "";

        if (email.isEmpty() || password.isEmpty()) {
            com.catatDuit.app.utils.CustomToast.showError(this, "Email dan password wajib diisi");
            return;
        }

        if (isLoginMode) {
            authViewModel.login(email, password);
        } else {
            if (name.isEmpty()) {
                com.catatDuit.app.utils.CustomToast.showError(this, "Nama lengkap wajib diisi saat pendaftaran");
                return;
            }
            authViewModel.register(name, email, password);
        }
    }

    private void observeViewModel() {
        authViewModel.getAuthStateLiveData().observe(this, authState -> {
            if (authState == null) return;

            switch (authState.status) {
                case LOADING:
                    progressBar.setVisibility(View.VISIBLE);
                    btnSubmit.setEnabled(false);
                    break;
                case SUCCESS:
                    btnSubmit.setEnabled(false);
                    if (authState.userId != null && !authState.userId.isEmpty()) {
                        // Tunggu sinkronisasi selesai sebelum navigasi ke halaman utama
                        com.catatDuit.app.data.sync.CloudSyncManager.syncAll(getApplicationContext(), authState.userId,
                                new com.catatDuit.app.data.sync.CloudSyncManager.SyncCallback() {
                                    @Override
                                    public void onSuccess() {
                                        progressBar.setVisibility(View.GONE);
                                        com.catatDuit.app.utils.CustomToast.showSuccess(AuthActivity.this, "Berhasil masuk: " + authState.email);
                                        navigateToMain();
                                    }

                                    @Override
                                    public void onError(String error) {
                                        progressBar.setVisibility(View.GONE);
                                        com.catatDuit.app.utils.CustomToast.showSuccess(AuthActivity.this, "Berhasil masuk: " + authState.email);
                                        navigateToMain();
                                    }
                                });
                    } else {
                        progressBar.setVisibility(View.GONE);
                        com.catatDuit.app.utils.CustomToast.showSuccess(this, "Berhasil masuk: " + authState.email);
                        navigateToMain();
                    }
                    break;
                case ERROR:
                    progressBar.setVisibility(View.GONE);
                    btnSubmit.setEnabled(true);
                    com.catatDuit.app.utils.CustomToast.showError(this, authState.message != null ? authState.message : "Terjadi kesalahan");
                    break;
            }
        });
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
