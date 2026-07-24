package com.catatDuit.app.ui.categories;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.catatDuit.app.data.local.entity.Kategori;
import com.catatDuit.app.data.repository.KategoriRepository;

import java.util.List;

public class KategoriViewModel extends AndroidViewModel {

    private final KategoriRepository repository;

    public KategoriViewModel(@NonNull Application application) {
        super(application);
        repository = new KategoriRepository(application);
    }

    public LiveData<List<Kategori>> getAllKategori() {
        return repository.getAllKategori();
    }

    public LiveData<List<Kategori>> getKategoriByTipe(String tipe) {
        return repository.getKategoriByTipe(tipe);
    }

    public void insert(String nama, int warna, String tipe) {
        Kategori k = new Kategori(nama, warna, tipe, false);
        repository.insert(k);
    }

    public void update(Kategori kategori) {
        repository.update(kategori);
    }

    public void delete(Kategori kategori) {
        repository.delete(kategori);
    }
}
