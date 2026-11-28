package com.freshsave.app.network;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    // 10.0.2.2 = localhost du PC, vu depuis l'emulateur Android.
    // 8088 = port du Gateway sur ta machine (8080 est occupe par Oracle).
    // Telephone reel : remplacer par l'IP du PC, ex. http://192.168.1.20:8088/
    private static final String BASE_URL = "http://10.0.2.2:8088/";

    private static FreshSaveApiService apiService;

    private RetrofitClient() {
    }

    public static synchronized FreshSaveApiService getApiService() {
        if (apiService == null) {
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(5, TimeUnit.SECONDS)
                    .readTimeout(10, TimeUnit.SECONDS)
                    .build();

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            apiService = retrofit.create(FreshSaveApiService.class);
        }
        return apiService;
    }
}
