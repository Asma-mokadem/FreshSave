package com.freshsave.app.network;

import com.freshsave.app.model.AdviceItem;
import com.freshsave.app.model.AlertItem;
import com.freshsave.app.model.FoodItem;
import com.freshsave.app.model.FoodRequest;
import com.freshsave.app.model.FoodResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface FreshSaveApiService {

    @GET("api/v1/foods")
    Call<List<FoodItem>> getAllFoods();

    @GET("api/v1/foods/expiring")
    Call<List<FoodItem>> getExpiringFoods(@Query("days") int days);

    @POST("api/v1/foods")
    Call<FoodResponse> createFood(@Body FoodRequest request);

    @PUT("api/v1/foods/{id}")
    Call<FoodItem> updateFood(@Path("id") long id, @Body FoodRequest request);

    @DELETE("api/v1/foods/{id}")
    Call<Void> deleteFood(@Path("id") long id);

    @GET("api/v1/foods/alerts")
    Call<List<AlertItem>> getAlerts();

    @GET("api/v1/foods/alerts")
    Call<List<AlertItem>> getAlerts(@Query("onlyPending") boolean onlyPending);

    @GET("api/v1/foods/advice")
    Call<List<AdviceItem>> getAdviceByCategory(@Query("category") String category);
}
