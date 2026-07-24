package com.catatDuit.app.ui.transaksi;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.catatDuit.app.data.local.entity.Transaksi;
import com.catatDuit.app.data.repository.AuthRepository;
import com.catatDuit.app.data.repository.TransaksiRepository;

import java.util.List;

public class TransaksiViewModel extends AndroidViewModel {

    private final TransaksiRepository repository;
    private final AuthRepository authRepository;
    private final LiveData<List<Transaksi>> allTransaksi;
    private final LiveData<Double> totalPemasukan;
    private final LiveData<Double> totalPengeluaran;
    private final MediatorLiveData<Double> saldoLiveData = new MediatorLiveData<>();

    public TransaksiViewModel(@NonNull Application application) {
        super(application);
        repository = new TransaksiRepository(application);
        authRepository = new AuthRepository(application);
        allTransaksi = repository.getAllTransaksi();

        totalPemasukan = repository.getTotalByTipe("pemasukan");
        totalPengeluaran = repository.getTotalByTipe("pengeluaran");

        setupSaldoMediator();
    }

    private void setupSaldoMediator() {
        saldoLiveData.addSource(totalPemasukan, val -> calculateSaldo());
        saldoLiveData.addSource(totalPengeluaran, val -> calculateSaldo());
    }

    private void calculateSaldo() {
        double pem = totalPemasukan.getValue() != null ? totalPemasukan.getValue() : 0.0;
        double peng = totalPengeluaran.getValue() != null ? totalPengeluaran.getValue() : 0.0;
        saldoLiveData.setValue(pem - peng);
    }

    public LiveData<List<Transaksi>> getAllTransaksi() {
        return allTransaksi;
    }

    public LiveData<List<Transaksi>> getTransaksiByTipe(String tipe) {
        return repository.getTransaksiByTipe(tipe);
    }

    public LiveData<Double> getTotalPemasukan() {
        return totalPemasukan;
    }

    public LiveData<Double> getTotalPengeluaran() {
        return totalPengeluaran;
    }

    public LiveData<Double> getTotalByTipeAndPeriod(String tipe, long startDate, long endDate) {
        return repository.getTotalByTipeAndPeriod(tipe, startDate, endDate);
    }

    public LiveData<Double> getSaldo() {
        return saldoLiveData;
    }

    public LiveData<List<com.catatDuit.app.data.model.KategoriSummary>> getKategoriSummaries(String tipe) {
        return repository.getKategoriSummaries(tipe);
    }

    public LiveData<List<com.catatDuit.app.data.model.KategoriSummary>> getKategoriSummariesByPeriod(String tipe, long startDate, long endDate) {
        return repository.getKategoriSummariesByPeriod(tipe, startDate, endDate);
    }

    // insert dengan callback
    public void insert(double jumlah, String tipe, String kategori, String catatan,
                       String fotoStrukUrl, Double lat, Double lng, String namaLokasi,
                       TransaksiRepository.TransactionCallback callback) {
        String currentUserId = authRepository.getCurrentUserId();
        long now = System.currentTimeMillis();
        Transaksi transaksi = new Transaksi(
                jumlah,
                tipe,
                kategori,
                catatan,
                fotoStrukUrl,
                lat,
                lng,
                namaLokasi,
                now,
                currentUserId
        );
        repository.insert(transaksi, callback);
    }

    public void update(Transaksi transaksi, TransaksiRepository.TransactionCallback callback) {
        repository.update(transaksi, callback);
    }

    public void delete(Transaksi transaksi) {
        repository.delete(transaksi);
    }

    public void delete(Transaksi transaksi, TransaksiRepository.TransactionCallback callback) {
        repository.delete(transaksi, callback);
    }
}
