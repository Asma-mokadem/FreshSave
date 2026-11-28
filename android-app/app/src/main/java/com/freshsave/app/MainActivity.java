package com.freshsave.app;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.freshsave.app.model.FoodItem;
import com.freshsave.app.network.RetrofitClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private TextView txtResult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtResult = findViewById(R.id.txtResult);
        Button btnTest = findViewById(R.id.btnTest);
        btnTest.setOnClickListener(v -> testConnection());
    }

    private void testConnection() {
        txtResult.setText("Connexion en cours...");

        RetrofitClient.getApiService().getAllFoods().enqueue(new Callback<List<FoodItem>>() {
            @Override
            public void onResponse(Call<List<FoodItem>> call, Response<List<FoodItem>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("Connexion OK : ").append(response.body().size()).append(" aliment(s)\n\n");
                    for (FoodItem food : response.body()) {
                        sb.append("- ").append(food.getName())
                                .append(" (").append(food.getCategory()).append(")")
                                .append(" expire le ").append(food.getExpirationDate())
                                .append(" [J-").append(food.getDaysRemaining()).append("]\n");
                    }
                    txtResult.setText(sb.toString());
                } else {
                    txtResult.setText("Erreur HTTP " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<FoodItem>> call, Throwable t) {
                txtResult.setText("Serveur inaccessible : " + t.getMessage());
            }
        });
    }
}
