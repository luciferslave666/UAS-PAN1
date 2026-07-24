package com.catatDuit.app.data.local.entity;

import androidx.annotation.NonNull;
import com.google.firebase.firestore.DocumentId;

public class Kategori {

    @DocumentId
    public String id;

    @NonNull
    public String nama;

    public int warna;

    @NonNull
    public String tipe;

    public boolean isDefault;

    public Kategori() {
    }

    public Kategori(@NonNull String nama, int warna, @NonNull String tipe, boolean isDefault) {
        this.nama = nama;
        this.warna = warna;
        this.tipe = tipe;
        this.isDefault = isDefault;
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public int getWarna() { return warna; }
    public void setWarna(int warna) { this.warna = warna; }
    public String getTipe() { return tipe; }
    public void setTipe(String tipe) { this.tipe = tipe; }
    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean isDefault) { this.isDefault = isDefault; }
}
