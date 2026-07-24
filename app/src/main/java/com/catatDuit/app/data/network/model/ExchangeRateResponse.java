package com.catatDuit.app.data.network.model;

import com.google.gson.annotations.SerializedName;
import java.util.Map;

/**
 * Response model untuk Exchange Rate API (https://open.er-api.com/).
 * Hanya field 'rates' yang digunakan oleh aplikasi ini.
 */
public class ExchangeRateResponse {

    // result dan base_code tidak dipakai — field tetap ada untuk deserialisasi JSON
    @SerializedName("result")
    private String result;

    @SerializedName("base_code")
    private String baseCode;

    @SerializedName("rates")
    private Map<String, Double> rates;

    public Map<String, Double> getRates() {
        return rates;
    }

    public void setRates(Map<String, Double> rates) {
        this.rates = rates;
    }
}
