package com.catatDuit.app.data.local.entity;

import com.google.firebase.firestore.DocumentId;

public class Transaksi implements java.io.Serializable {

    @DocumentId
    private String id;

    private double jumlah;
    private String tipe; // "pemasukan" / "pengeluaran"
    private String kategori;
    private String catatan;
    private String fotoStrukUrl;
    private Double latitude;
    private Double longitude;
    private String namaLokasi;
    private long tanggal; // epoch millis
    private String userId;

    public Transaksi() {
    }

    public Transaksi(double jumlah, String tipe, String kategori, String catatan,
                     String fotoStrukUrl, Double latitude, Double longitude, String namaLokasi,
                     long tanggal, String userId) {
        this.jumlah = jumlah;
        this.tipe = tipe;
        this.kategori = kategori;
        this.catatan = catatan;
        this.fotoStrukUrl = fotoStrukUrl;
        this.latitude = latitude;
        this.longitude = longitude;
        this.namaLokasi = namaLokasi;
        this.tanggal = tanggal;
        this.userId = userId;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public double getJumlah() {
        return jumlah;
    }

    public void setJumlah(double jumlah) {
        this.jumlah = jumlah;
    }

    public String getTipe() {
        return tipe;
    }

    public void setTipe(String tipe) {
        this.tipe = tipe;
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = kategori;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = catatan;
    }

    public String getFotoStrukUrl() {
        return fotoStrukUrl;
    }

    public void setFotoStrukUrl(String fotoStrukUrl) {
        this.fotoStrukUrl = fotoStrukUrl;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public String getNamaLokasi() {
        return namaLokasi;
    }

    public void setNamaLokasi(String namaLokasi) {
        this.namaLokasi = namaLokasi;
    }

    public long getTanggal() {
        return tanggal;
    }

    public void setTanggal(long tanggal) {
        this.tanggal = tanggal;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
}
