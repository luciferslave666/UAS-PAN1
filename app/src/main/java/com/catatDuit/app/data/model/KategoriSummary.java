package com.catatDuit.app.data.model;

public class KategoriSummary {
    private String kategori;
    private double totalAmount;
    private int itemCount;

    public KategoriSummary(String kategori, double totalAmount, int itemCount) {
        this.kategori = kategori;
        this.totalAmount = totalAmount;
        this.itemCount = itemCount;
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = kategori;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public int getItemCount() {
        return itemCount;
    }

    public void setItemCount(int itemCount) {
        this.itemCount = itemCount;
    }
}
