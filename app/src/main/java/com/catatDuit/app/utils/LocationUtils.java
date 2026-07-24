package com.catatDuit.app.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class LocationUtils {

    // FIX: Background thread untuk operasi Geocoder yang blocking (mencegah ANR)
    private static final Executor bgExecutor = Executors.newSingleThreadExecutor();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface LocationCallback {
        void onLocationFetched(double lat, double lng, String locationName);
        void onError(String error);
    }

    public static boolean hasLocationPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public static void getCurrentLocation(Context context, LocationCallback callback) {
        if (!hasLocationPermission(context)) {
            callback.onError("Izin lokasi belum diberikan");
            return;
        }

        try {
            FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(context);
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .addOnSuccessListener(location -> {
                        if (location != null) {
                            double lat = location.getLatitude();
                            double lng = location.getLongitude();
                            // FIX: Jalankan Geocoder di background thread agar tidak blocking UI
                            bgExecutor.execute(() -> {
                                String addressName = getAddressFromCoordinates(context, lat, lng);
                                mainHandler.post(() -> callback.onLocationFetched(lat, lng, addressName));
                            });
                        } else {
                            callback.onError("Gagal mendapatkan lokasi GPS terkini");
                        }
                    })
                    .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
        } catch (SecurityException e) {
            callback.onError("Izin lokasi ditolak: " + e.getLocalizedMessage());
        }
    }

    public static String getAddressFromCoordinates(Context context, double lat, double lng) {
        try {
            Geocoder geocoder = new Geocoder(context, new Locale("id", "ID"));
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    String feature = addr.getFeatureName();
                    String locality = addr.getLocality();
                    return (feature != null ? feature : "") + (locality != null ? ", " + locality : "");
                } else {
                    String subLocality = addr.getSubLocality();
                    String locality = addr.getLocality();
                    return (subLocality != null ? subLocality : "") + (locality != null ? ", " + locality : "");
                }
            }
        } catch (IOException e) {
            // Geocoder failure fallback
        }
        return String.format(Locale.getDefault(), "Lat: %.4f, Lng: %.4f", lat, lng);
    }
}
