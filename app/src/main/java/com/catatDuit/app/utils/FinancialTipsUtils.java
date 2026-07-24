package com.catatDuit.app.utils;

import java.util.Random;

public class FinancialTipsUtils {

    // FIX: static final — satu instance untuk seluruh lifetime app, tidak dibuat ulang tiap panggilan
    private static final Random RANDOM = new Random();

    private static final String[] TIPS = {
        "Selalu catat pengeluaran sekecil apa pun untuk menghindari kebocoran anggaran.",
        "Gunakan prinsip 50/30/20: 50% kebutuhan, 30% keinginan, dan 20% tabungan/investasi.",
        "Siapkan dana darurat minimal 3 hingga 6 kali pengeluaran bulanan Anda.",
        "Hindari utang konsumtif; utamakan membeli barang sesuai dengan kemampuan riil Anda.",
        "Rencanakan belanja bulanan dengan daftar belanja agar tidak impulsif.",
        "Bedakan dengan jelas antara keinginan dan kebutuhan sebelum melakukan transaksi.",
        "Mulailah berinvestasi sedini mungkin untuk menikmati kekuatan bunga berbunga (compounding interest).",
        "Buat anggaran di awal bulan dan usahakan disiplin mematuhinya hingga akhir bulan.",
        "Gunakan fitur Scan Struk CatatDuit secara rutin untuk pencatatan instan tanpa ribet!"
    };

    public static String getRandomTip() {
        return TIPS[RANDOM.nextInt(TIPS.length)];
    }
}
