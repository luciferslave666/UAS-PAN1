package com.catatDuit.app.data.network;

import com.catatDuit.app.data.network.model.ExchangeRateResponse;
import retrofit2.Call;
import retrofit2.http.GET;

public interface ApiService {

    @GET("v6/latest/USD")
    Call<ExchangeRateResponse> getLatestRates();
}
