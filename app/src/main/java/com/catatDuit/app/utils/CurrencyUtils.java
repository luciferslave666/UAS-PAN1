package com.catatDuit.app.utils;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CurrencyUtils {

    // FIX: static final — tidak buat ulang SimpleDateFormat di setiap item RecyclerView
    // SimpleDateFormat tidak thread-safe, tapi Android RecyclerView bind di main thread
    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("id", "ID"));

    public static String formatRupiah(double amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
        return formatter.format(amount).replace("Rp", "Rp ");
    }

    public static String formatDate(long timeInMillis) {
        return DATE_FORMAT.format(new Date(timeInMillis));
    }
}
