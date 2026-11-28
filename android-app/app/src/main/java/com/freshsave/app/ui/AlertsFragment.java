package com.freshsave.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.freshsave.app.R;
import com.freshsave.app.adapter.AlertAdapter;
import com.freshsave.app.model.AlertItem;
import com.freshsave.app.network.RetrofitClient;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AlertsFragment extends Fragment {

    private final AlertAdapter adapter = new AlertAdapter();
    private TextView txtStatus;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_alerts, container, false);
        txtStatus = view.findViewById(R.id.txtAlertsStatus);
        RecyclerView recycler = view.findViewById(R.id.recyclerAlerts);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadAlerts();
    }

    private void loadAlerts() {
        txtStatus.setText("Chargement...");
        RetrofitClient.getApiService().getAlerts(false).enqueue(new Callback<List<AlertItem>>() {
            @Override
            public void onResponse(Call<List<AlertItem>> call, Response<List<AlertItem>> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    adapter.setItems(response.body());
                    txtStatus.setText(response.body().isEmpty()
                            ? "Aucune alerte pour le moment."
                            : response.body().size() + " alerte(s)");
                } else if (response.code() == 503) {
                    adapter.setItems(java.util.Collections.emptyList());
                    txtStatus.setText("Service d'alertes temporairement indisponible. Reessayez plus tard.");
                } else {
                    txtStatus.setText("Erreur serveur (code " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<AlertItem>> call, Throwable t) {
                if (!isAdded()) {
                    return;
                }
                txtStatus.setText("Serveur inaccessible, verifiez votre connexion");
            }
        });
    }
}
