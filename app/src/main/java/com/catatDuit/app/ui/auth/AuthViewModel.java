package com.catatDuit.app.ui.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.catatDuit.app.data.repository.AuthRepository;

public class AuthViewModel extends AndroidViewModel {

    public static class AuthState {
        public enum Status { LOADING, SUCCESS, ERROR }
        public final Status status;
        public final String userId;
        public final String email;
        public final String message;

        private AuthState(Status status, String userId, String email, String message) {
            this.status = status;
            this.userId = userId;
            this.email = email;
            this.message = message;
        }

        public static AuthState loading() {
            return new AuthState(Status.LOADING, null, null, null);
        }

        public static AuthState success(String userId, String email) {
            return new AuthState(Status.SUCCESS, userId, email, null);
        }

        public static AuthState error(String message) {
            return new AuthState(Status.ERROR, null, null, message);
        }
    }

    private final AuthRepository authRepository;
    private final MutableLiveData<AuthState> authStateLiveData = new MutableLiveData<>();

    public AuthViewModel(@NonNull Application application) {
        super(application);
        authRepository = new AuthRepository(application);
    }

    public LiveData<AuthState> getAuthStateLiveData() {
        return authStateLiveData;
    }

    public boolean isLoggedIn() {
        return authRepository.isLoggedIn();
    }

    public void login(String email, String password) {
        authStateLiveData.setValue(AuthState.loading());
        authRepository.login(email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(String userId, String email) {
                authStateLiveData.setValue(AuthState.success(userId, email));
            }

            @Override
            public void onError(String errorMessage) {
                authStateLiveData.setValue(AuthState.error(errorMessage));
            }
        });
    }

    public void register(String name, String email, String password) {
        authStateLiveData.setValue(AuthState.loading());
        authRepository.register(name, email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(String userId, String email) {
                authStateLiveData.setValue(AuthState.success(userId, email));
            }

            @Override
            public void onError(String errorMessage) {
                authStateLiveData.setValue(AuthState.error(errorMessage));
            }
        });
    }

    public void loginWithGoogle(String idToken) {
        authStateLiveData.setValue(AuthState.loading());
        authRepository.firebaseSignInWithGoogle(idToken, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(String userId, String email) {
                authStateLiveData.setValue(AuthState.success(userId, email));
            }

            @Override
            public void onError(String errorMessage) {
                authStateLiveData.setValue(AuthState.error(errorMessage));
            }
        });
    }

}
