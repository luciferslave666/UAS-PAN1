package com.catatDuit.app.data.repository;

import android.app.Application;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.catatDuit.app.data.local.entity.Transaksi;
import com.catatDuit.app.data.model.KategoriSummary;
import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransaksiRepository {

    private static final String TAG = "TransaksiRepository";
    private FirebaseFirestore db;
    private final AuthRepository authRepository;

    // Cached LiveData + listeners so each query has exactly ONE persistent snapshot listener.
    // This prevents the bug where calling getAllTransaksi() multiple times created multiple
    // independent MutableLiveData objects that were never updated after first emission.
    private MutableLiveData<List<Transaksi>> allTransaksiLiveData;
    private ListenerRegistration allTransaksiListener;

    private final Map<String, MutableLiveData<List<Transaksi>>> tipeListenerMap = new HashMap<>();
    private final Map<String, ListenerRegistration> tipeRegistrationMap = new HashMap<>();

    private MutableLiveData<Double> totalPemasukanLiveData;
    private MutableLiveData<Double> totalPengeluaranLiveData;
    private ListenerRegistration totalPemasukanListener;
    private ListenerRegistration totalPengeluaranListener;

    public interface TransactionCallback {
        void onSuccess();
        void onError(String error);
    }

    public TransaksiRepository(Application application) {
        // 'application' tidak disimpan — tidak dipakai dalam class ini
        this.authRepository = new AuthRepository(application);
        if (!FirebaseApp.getApps(application).isEmpty()) {
            db = FirebaseFirestore.getInstance();
        }
    }

    private CollectionReference getCollection() {
        if (db == null) return null;
        return db.collection("transaksi");
    }

    private String getUserId() {
        return authRepository.getCurrentUserId();
    }

    public void insert(Transaksi transaksi) {
        insert(transaksi, null);
    }

    public void insert(Transaksi transaksi, TransactionCallback callback) {
        if (db == null || getUserId() == null) {
            if (callback != null) callback.onError("Firebase belum siap atau akun tidak ditemukan");
            return;
        }
        transaksi.setUserId(getUserId());
        getCollection().add(transaksi)
                .addOnSuccessListener(docRef -> {
                    Log.d(TAG, "Transaksi added with ID: " + docRef.getId());
                    // A write can be accepted to the local queue first. Only report success
                    // after Firestore confirms all pending writes with the server.
                    db.waitForPendingWrites()
                            .addOnSuccessListener(ignored -> {
                                if (callback != null) callback.onSuccess();
                            })
                            .addOnFailureListener(e -> {
                                if (callback != null) callback.onError(getErrorMessage(e));
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error adding transaksi", e);
                    if (callback != null) callback.onError(getErrorMessage(e));
                });
    }

    public void update(Transaksi transaksi) {
        update(transaksi, null);
    }

    public void update(Transaksi transaksi, TransactionCallback callback) {
        if (db == null || transaksi.getId() == null) {
            if (callback != null) callback.onError("Transaksi atau Firebase tidak ditemukan");
            return;
        }
        getCollection().document(transaksi.getId()).set(transaksi)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Transaksi updated");
                    db.waitForPendingWrites()
                            .addOnSuccessListener(ignored -> {
                                if (callback != null) callback.onSuccess();
                            })
                            .addOnFailureListener(e -> {
                                if (callback != null) callback.onError(getErrorMessage(e));
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error updating transaksi", e);
                    if (callback != null) callback.onError(getErrorMessage(e));
                });
    }

    private String getErrorMessage(Exception error) {
        String message = error != null ? error.getLocalizedMessage() : null;
        return message != null && !message.trim().isEmpty() ? message : "Gagal menyimpan transaksi";
    }

    public void delete(Transaksi transaksi) {
        delete(transaksi, null);
    }

    public void delete(Transaksi transaksi, TransactionCallback callback) {
        if (db == null || transaksi.getId() == null) {
            if (callback != null) callback.onError("Transaksi atau Firebase tidak ditemukan");
            return;
        }
        getCollection().document(transaksi.getId()).delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Transaksi deleted");
                    if (callback != null) callback.onSuccess();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting transaksi", e);
                    if (callback != null) callback.onError(getErrorMessage(e));
                });
    }

    // getTransaksiById() dihapus — dead code, tidak dipanggil di mana pun

    /**
     * Returns a cached LiveData backed by a single persistent Firestore listener.
     * Calling this method multiple times always returns the same LiveData instance,
     * so observers always receive real-time updates without leaking extra listeners.
     */
    public LiveData<List<Transaksi>> getAllTransaksi() {
        if (allTransaksiLiveData != null && allTransaksiListener != null) return allTransaksiLiveData;

        String userId = getUserId();
        if (db == null || userId == null) return new MutableLiveData<>();

        allTransaksiLiveData = new MutableLiveData<>();

        // PENTING: Tidak menggunakan .orderBy() di Firestore karena membutuhkan Composite Index
        // yang harus dikonfigurasi manual di Firebase Console.
        // Sebagai gantinya, data diurutkan secara lokal setelah diterima dari Firestore.
        allTransaksiListener = getCollection()
                .whereEqualTo("userId", userId)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.w(TAG, "getAllTransaksi listen failed: " + e.getMessage());
                        return;
                    }
                    List<Transaksi> list = new ArrayList<>();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            Transaksi t = doc.toObject(Transaksi.class);
                            t.setId(doc.getId());
                            list.add(t);
                        }
                    }
                    // Sort secara lokal berdasarkan tanggal (terbaru dulu)
                    list.sort((a, b) -> Long.compare(b.getTanggal(), a.getTanggal()));
                    allTransaksiLiveData.postValue(list);
                });
        return allTransaksiLiveData;
    }

    /**
     * Returns a cached LiveData per tipe, backed by a single persistent listener.
     */
    public LiveData<List<Transaksi>> getTransaksiByTipe(String tipe) {
        if (tipeListenerMap.containsKey(tipe) && tipeRegistrationMap.containsKey(tipe)) return tipeListenerMap.get(tipe);

        String userId = getUserId();
        if (db == null || userId == null) return new MutableLiveData<>();

        MutableLiveData<List<Transaksi>> liveData = new MutableLiveData<>();
        tipeListenerMap.put(tipe, liveData);

        // Tidak menggunakan .orderBy() — sort lokal untuk menghindari kebutuhan Composite Index Firestore
        ListenerRegistration reg = getCollection()
                .whereEqualTo("userId", userId)
                .whereEqualTo("tipe", tipe)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;
                    List<Transaksi> list = new ArrayList<>();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            Transaksi t = doc.toObject(Transaksi.class);
                            t.setId(doc.getId());
                            list.add(t);
                        }
                    }
                    // Sort lokal berdasarkan tanggal (terbaru dulu)
                    list.sort((a, b) -> Long.compare(b.getTanggal(), a.getTanggal()));
                    liveData.postValue(list);
                });
        tipeRegistrationMap.put(tipe, reg);
        return liveData;
    }

    // getTransaksiByKategori() dihapus — dead code, tidak dipanggil di mana pun


    // searchTransaksi() dihapus — dead code, pencarian dilakukan secara lokal di TransactionsFragment


    public LiveData<Double> getTotalByTipe(String tipe) {
        // Cache total listeners so saldo calculation doesn't multiply listeners
        if ("pemasukan".equals(tipe) && totalPemasukanLiveData != null) return totalPemasukanLiveData;
        if ("pengeluaran".equals(tipe) && totalPengeluaranLiveData != null) return totalPengeluaranLiveData;

        MutableLiveData<Double> liveData = new MutableLiveData<>();
        String userId = getUserId();
        if (db == null || userId == null) return liveData;

        ListenerRegistration reg = getCollection()
                .whereEqualTo("userId", userId)
                .whereEqualTo("tipe", tipe)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;
                    double total = 0.0;
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            Double jumlah = doc.getDouble("jumlah");
                            if (jumlah != null) total += jumlah;
                        }
                    }
                    liveData.postValue(total);
                });

        if ("pemasukan".equals(tipe)) {
            totalPemasukanLiveData = liveData;
            totalPemasukanListener = reg;
        } else if ("pengeluaran".equals(tipe)) {
            totalPengeluaranLiveData = liveData;
            totalPengeluaranListener = reg;
        }
        return liveData;
    }

    private final Map<String, MutableLiveData<Double>> totalByTipeAndPeriodCache = new HashMap<>();
    private final Map<String, ListenerRegistration> totalByTipeAndPeriodReg = new HashMap<>();

    public LiveData<Double> getTotalByTipeAndPeriod(String tipe, long startDate, long endDate) {
        String key = tipe + "_" + startDate + "_" + endDate;
        if (totalByTipeAndPeriodCache.containsKey(key) && totalByTipeAndPeriodReg.containsKey(key))
            return totalByTipeAndPeriodCache.get(key);

        MutableLiveData<Double> liveData = new MutableLiveData<>();
        totalByTipeAndPeriodCache.put(key, liveData);
        String userId = getUserId();
        if (db == null || userId == null) return liveData;

        ListenerRegistration reg = getCollection()
                .whereEqualTo("userId", userId)
                .whereEqualTo("tipe", tipe)
                .whereGreaterThanOrEqualTo("tanggal", startDate)
                .whereLessThanOrEqualTo("tanggal", endDate)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;
                    double total = 0.0;
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            Double jumlah = doc.getDouble("jumlah");
                            if (jumlah != null) total += jumlah;
                        }
                    }
                    liveData.postValue(total);
                });
        totalByTipeAndPeriodReg.put(key, reg);
        return liveData;
    }

    public LiveData<List<KategoriSummary>> getKategoriSummaries(String tipe) {
        MutableLiveData<List<KategoriSummary>> liveData = new MutableLiveData<>();
        String userId = getUserId();
        if (db == null || userId == null) return liveData;

        getCollection()
                .whereEqualTo("userId", userId)
                .whereEqualTo("tipe", tipe)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;
                    Map<String, KategoriSummary> map = new HashMap<>();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            String kategori = doc.getString("kategori");
                            Double jumlah = doc.getDouble("jumlah");
                            if (kategori != null && jumlah != null) {
                                KategoriSummary summary = map.get(kategori);
                                if (summary == null) {
                                    summary = new KategoriSummary(kategori, 0.0, 0);
                                    map.put(kategori, summary);
                                }
                                summary.setTotalAmount(summary.getTotalAmount() + jumlah);
                                summary.setItemCount(summary.getItemCount() + 1);
                            }
                        }
                    }
                    List<KategoriSummary> list = new ArrayList<>(map.values());
                    list.sort((a, b) -> Double.compare(b.getTotalAmount(), a.getTotalAmount()));
                    liveData.postValue(list);
                });
        return liveData;
    }

    private final Map<String, MutableLiveData<List<KategoriSummary>>> kategoriSummariesByPeriodCache = new HashMap<>();
    private final Map<String, ListenerRegistration> kategoriSummariesByPeriodReg = new HashMap<>();

    public LiveData<List<KategoriSummary>> getKategoriSummariesByPeriod(String tipe, long startDate, long endDate) {
        String key = tipe + "_" + startDate + "_" + endDate;
        if (kategoriSummariesByPeriodCache.containsKey(key) && kategoriSummariesByPeriodReg.containsKey(key))
            return kategoriSummariesByPeriodCache.get(key);

        MutableLiveData<List<KategoriSummary>> liveData = new MutableLiveData<>();
        kategoriSummariesByPeriodCache.put(key, liveData);
        String userId = getUserId();
        if (db == null || userId == null) return liveData;

        ListenerRegistration reg = getCollection()
                .whereEqualTo("userId", userId)
                .whereEqualTo("tipe", tipe)
                .whereGreaterThanOrEqualTo("tanggal", startDate)
                .whereLessThanOrEqualTo("tanggal", endDate)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) return;
                    Map<String, KategoriSummary> map = new HashMap<>();
                    if (snapshots != null) {
                        for (QueryDocumentSnapshot doc : snapshots) {
                            String kategori = doc.getString("kategori");
                            Double jumlah = doc.getDouble("jumlah");
                            if (kategori != null && jumlah != null) {
                                KategoriSummary summary = map.get(kategori);
                                if (summary == null) {
                                    summary = new KategoriSummary(kategori, 0.0, 0);
                                    map.put(kategori, summary);
                                }
                                summary.setTotalAmount(summary.getTotalAmount() + jumlah);
                                summary.setItemCount(summary.getItemCount() + 1);
                            }
                        }
                    }
                    List<KategoriSummary> list = new ArrayList<>(map.values());
                    list.sort((a, b) -> Double.compare(b.getTotalAmount(), a.getTotalAmount()));
                    liveData.postValue(list);
                });
        kategoriSummariesByPeriodReg.put(key, reg);
        return liveData;
    }

    // getFilteredTransaksi() dihapus — dead code, filter dilakukan secara lokal di TransactionsFragment
}

