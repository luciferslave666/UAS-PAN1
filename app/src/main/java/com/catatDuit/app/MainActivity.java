package com.catatDuit.app;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.catatDuit.app.data.repository.AuthRepository;
import com.catatDuit.app.ui.auth.AuthActivity;
import com.catatDuit.app.ui.auth.PinLockActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private AuthRepository authRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        authRepository = new AuthRepository(this);

        if (!authRepository.isLoggedIn()) {
            redirectToAuth();
            return;
        }

        if (authRepository.isPinEnabled() && !authRepository.isSessionUnlocked()) {
            redirectToPinLock();
            return;
        }

        setContentView(R.layout.activity_main);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();
            BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
            NavigationUI.setupWithNavController(bottomNav, navController);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        com.catatDuit.app.utils.NotificationScheduler.scheduleDailyReminder(this);

        // Auto 2-Way Sync with Cloud
        String userId = authRepository.getCurrentUserId();
        if (userId != null && !userId.isEmpty()) {
            com.catatDuit.app.data.sync.CloudSyncManager.syncAll(getApplicationContext(), userId, null);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (authRepository != null && authRepository.isPinEnabled()) {
            if (!authRepository.isSessionUnlocked()) {
                redirectToPinLock();
                return;
            }
            authRepository.setSessionUnlocked();
        }
    }

    private void redirectToAuth() {
        Intent intent = new Intent(this, AuthActivity.class);
        startActivity(intent);
        finish();
    }

    private void redirectToPinLock() {
        Intent intent = new Intent(this, PinLockActivity.class);
        startActivity(intent);
        finish();
    }
}