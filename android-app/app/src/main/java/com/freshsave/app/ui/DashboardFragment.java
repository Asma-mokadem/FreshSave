package com.freshsave.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.freshsave.app.R;
import com.freshsave.app.model.AlertItem;
import com.freshsave.app.model.FoodItem;
import com.freshsave.app.network.RetrofitClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DashboardFragment extends Fragment {

    private static final int EXPIRING_DAYS = 3;

    private TextView txtTotal;
    private TextView txtExpiring;
    private TextView txtAlerts;
    private TextView txtDashStatus;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);
        txtTotal = view.findViewById(R.id.txtTotal);
        txtExpiring = view.findViewById(R.id.txtExpiring);
        txtAlerts = view.findViewById(R.id.txtAlerts);
        txtDashStatus = view.findViewById(R.id.txtDashStatus);

        view.findViewById(R.id.btnQuickAdd).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddFoodActivity.class)));
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStats();
    }

    private void loadStats() {
        txtDashStatus.setText("Chargement...");
        txtTotal.setText("-");
        txtExpiring.setText("-");
        txtAlerts.setText("-");

        RetrofitClient.getApiService().getAllFoods().enqueue(new Callback<List<FoodItem>>() {
            @Override
            public void onResponse(Call<List<FoodItem>> call, Response<List<FoodItem>> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    txtTotal.setText(String.valueOf(response.body().size()));
                    txtDashStatus.setText("Donnees a jour");
                } else {
                    txtTotal.setText("?");
                    txtDashStatus.setText("Erreur serveur (code " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<FoodItem>> call, Throwable t) {
                if (!isAdded()) {
                    return;
                }
                txtTotal.setText("?");
                txtDashStatus.setText("Serveur inaccessible, verifiez votre connexion");
            }
        });

        RetrofitClient.getApiService().getExpiringFoods(EXPIRING_DAYS).enqueue(new Callback<List<FoodItem>>() {
            @Override
            public void onResponse(Call<List<FoodItem>> call, Response<List<FoodItem>> response) {
                if (!isAdded()) {
                    return;
                }
                txtExpiring.setText(response.isSuccessful() && response.body() != null
                        ? String.valueOf(response.body().size()) : "?");
            }

            @Override
            public void onFailure(Call<List<FoodItem>> call, Throwable t) {
                if (isAdded()) {
                    txtExpiring.setText("?");
                }
            }
        });

        RetrofitClient.getApiService().getAlerts(true).enqueue(new Callback<List<AlertItem>>() {
            @Override
            public void onResponse(Call<List<AlertItem>> call, Response<List<AlertItem>> response) {
                if (!isAdded()) {
                    return;
                }
                txtAlerts.setText(response.isSuccessful() && response.body() != null
                        ? String.valueOf(response.body().size()) : "?");
            }

            @Override
            public void onFailure(Call<List<AlertItem>> call, Throwable t) {
                if (isAdded()) {
                    txtAlerts.setText("?");
                }
            }
        });
    }
}
