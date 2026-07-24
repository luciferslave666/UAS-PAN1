package com.catatDuit.app.data.repository;

import android.app.Application;
import android.graphics.Color;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.catatDuit.app.data.local.entity.Kategori;
import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class KategoriRepository {

    private static final String TAG = "KategoriRepository";
    private FirebaseFirestore db;
    private final AuthRepository authRepository;

    // Cache LiveData & listener agar tidak leak per pemanggilan (sama seperti TransaksiRepository)
    private MutableLiveData<List<Kategori>> allKategoriLiveData;
    private com.google.firebase.firestore.ListenerRegistration allKategoriListener;
    private final java.util.Map<String, MutableLiveData<List<Kategori>>> tipeKategoriMap = new java.util.HashMap<>();
    private final java.util.Map<String, com.google.firebase.firestore.ListenerRegistration> tipeKategoriListenerMap = new java.util.HashMap<>();

    public KategoriRepository(Application application) {
        authRepository = new AuthRepository(application);
        if (!FirebaseApp.getApps(application).isEmpty()) {
            db = FirebaseFirestore.getInstance();
            seedDefaultKategoriIfNeeded();
        }
    }

    private CollectionReference getCollection() {
        if (db == null) return null;
        String userId = authRepository.getCurrentUserId();
        if (userId == null) return null;
        return db.collection("users").document(userId).collection("kategori");
    }

    public LiveData<List<Kategori>> getAllKategori() {
        if (allKategoriLiveData != null && allKategoriListener != null) return allKategoriLiveData;

        CollectionReference ref = getCollection();
        if (ref == null) return new MutableLiveData<>();

        allKategoriLiveData = new MutableLiveData<>();

        allKategoriListener = ref.addSnapshotListener((snapshots, e) -> {
            if (e != null) {
                Log.w(TAG, "Listen failed.", e);
                return;
            }
            List<Kategori> list = new ArrayList<>();
            if (snapshots != null) {
                for (QueryDocumentSnapshot doc : snapshots) {
                    Kategori k = doc.toObject(Kategori.class);
                    k.setId(doc.getId());
                    list.add(k);
                }
            }
            allKategoriLiveData.postValue(list);
        });
        return allKategoriLiveData;
    }

    public LiveData<List<Kategori>> getKategoriByTipe(String tipe) {
        if (tipeKategoriMap.containsKey(tipe) && tipeKategoriListenerMap.containsKey(tipe)) return tipeKategoriMap.get(tipe);

        CollectionReference ref = getCollection();
        if (ref == null) return new MutableLiveData<>();

        MutableLiveData<List<Kategori>> liveData = new MutableLiveData<>();
        tipeKategoriMap.put(tipe, liveData);

        com.google.firebase.firestore.ListenerRegistration reg =
                ref.whereEqualTo("tipe", tipe).addSnapshotListener((snapshots, e) -> {
            if (e != null) return;
            List<Kategori> list = new ArrayList<>();
            if (snapshots != null) {
                for (QueryDocumentSnapshot doc : snapshots) {
                    Kategori k = doc.toObject(Kategori.class);
                    k.setId(doc.getId());
                    list.add(k);
                }
            }
            liveData.postValue(list);
        });
        tipeKategoriListenerMap.put(tipe, reg);
        return liveData;
    }

    public void insert(Kategori kategori) {
        CollectionReference ref = getCollection();
        if (ref == null) return;
        ref.add(kategori);
    }

    public void update(Kategori kategori) {
        CollectionReference ref = getCollection();
        if (ref == null || kategori.getId() == null) return;
        ref.document(kategori.getId()).set(kategori);
    }

    public void delete(Kategori kategori) {
        CollectionReference ref = getCollection();
        if (ref == null || kategori.getId() == null) return;
        ref.document(kategori.getId()).delete();
    }

    private void seedDefaultKategoriIfNeeded() {
        CollectionReference ref = getCollection();
        if (ref == null) return;

        // Cek marker — kalau sudah ada, seed sudah pernah dijalankan
        ref.document("_seedMarker").get().addOnSuccessListener(snapshot -> {
            if (snapshot == null || !snapshot.exists()) {
                seedDefaultKategori(ref);
            }
        });
    }

    private void seedDefaultKategori(CollectionReference ref) {
        Kategori[] defaults = new Kategori[]{
            new Kategori("Makanan & Minuman", Color.parseColor("#F44336"), "pengeluaran", true),
            new Kategori("Transportasi", Color.parseColor("#2196F3"), "pengeluaran", true),
            new Kategori("Belanja", Color.parseColor("#E91E63"), "pengeluaran", true),
            new Kategori("Tagihan & Utilitas", Color.parseColor("#FF9800"), "pengeluaran", true),
            new Kategori("Hiburan", Color.parseColor("#9C27B0"), "pengeluaran", true),
            new Kategori("Kesehatan", Color.parseColor("#00BCD4"), "pengeluaran", true),
            new Kategori("Pendidikan", Color.parseColor("#795548"), "pengeluaran", true),
            new Kategori("Tempat Tinggal", Color.parseColor("#3F51B5"), "pengeluaran", true),
            new Kategori("Donasi / Sosial", Color.parseColor("#8BC34A"), "pengeluaran", true),
            new Kategori("Gaji", Color.parseColor("#4CAF50"), "pemasukan", true),
            new Kategori("Bonus / THR", Color.parseColor("#8BC34A"), "pemasukan", true),
            new Kategori("Investasi", Color.parseColor("#009688"), "pemasukan", true),
            new Kategori("Penjualan", Color.parseColor("#FFC107"), "pemasukan", true),
            new Kategori("Hadiah", Color.parseColor("#FF5722"), "pemasukan", true),
            new Kategori("Pengembalian Dana", Color.parseColor("#00BCD4"), "pemasukan", true)
        };
        com.google.firebase.firestore.WriteBatch batch = db.batch();
        for (Kategori k : defaults) {
            batch.set(ref.document(), k);
        }
        // Marker agar tidak seed ulang
        java.util.Map<String, Object> marker = new java.util.HashMap<>();
        marker.put("_seeded", true);
        batch.set(ref.document("_seedMarker"), marker);
        batch.commit().addOnFailureListener(e ->
            Log.w(TAG, "Gagal seed kategori default", e)
        );
    }

    public static int getDefaultColorForCategory(String nama) {
        if (nama == null) return Color.parseColor("#607D8B");
        String key = nama.trim().toLowerCase();

        if (key.contains("makan") || key.contains("minum") || key.contains("kuliner")) return Color.parseColor("#F44336");
        if (key.contains("transport") || key.contains("bensin") || key.contains("ojek") || key.contains("parkir")) return Color.parseColor("#2196F3");
        if (key.contains("belanja") || key.contains("shopping") || key.contains("mall")) return Color.parseColor("#E91E63");
        if (key.contains("tagihan") || key.contains("utilitas") || key.contains("listrik") || key.contains("air") || key.contains("pulsa")) return Color.parseColor("#FF9800");
        if (key.contains("hiburan") || key.contains("nonton") || key.contains("game") || key.contains("hobi")) return Color.parseColor("#9C27B0");
        if (key.contains("sehat") || key.contains("obat") || key.contains("dokter") || key.contains("rumah sakit")) return Color.parseColor("#00BCD4");
        if (key.contains("didik") || key.contains("sekolah") || key.contains("kuliah") || key.contains("buku")) return Color.parseColor("#795548");
        if (key.contains("tempat tinggal") || key.contains("kos") || key.contains("sewa") || key.contains("rumah")) return Color.parseColor("#3F51B5");
        if (key.contains("donasi") || key.contains("zakat") || key.contains("sedekah") || key.contains("infaq")) return Color.parseColor("#8BC34A");
        if (key.contains("gaji") || key.contains("paycheck") || key.contains("upah")) return Color.parseColor("#4CAF50");
        if (key.contains("bonus") || key.contains("thr") || key.contains("insentif")) return Color.parseColor("#8BC34A");
        if (key.contains("investasi") || key.contains("saham") || key.contains("reksa") || key.contains("crypto")) return Color.parseColor("#009688");
        if (key.contains("jual") || key.contains("usaha") || key.contains("bisnis") || key.contains("dagang")) return Color.parseColor("#FFC107");
        if (key.contains("hadiah") || key.contains("kado") || key.contains("giveaway")) return Color.parseColor("#FF5722");
        if (key.contains("cashback") || key.contains("refund") || key.contains("pengembalian")) return Color.parseColor("#00BCD4");
        return Color.parseColor("#607D8B");
    }

    public static String getCategoryInitial(String nama) {
        if (nama == null || nama.trim().isEmpty()) return "L";
        return nama.trim().substring(0, 1).toUpperCase();
    }
}
