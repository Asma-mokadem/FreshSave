package com.freshsave.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.freshsave.app.R;
import com.freshsave.app.adapter.AdviceAdapter;
import com.freshsave.app.model.AdviceItem;
import com.freshsave.app.network.RetrofitClient;
import com.freshsave.app.util.CategoryUtils;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdviceFragment extends Fragment {

    private final AdviceAdapter adapter = new AdviceAdapter();
    private TextView txtStatus;
    private Spinner spinner;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_advice, container, false);
        txtStatus = view.findViewById(R.id.txtAdviceStatus);
        spinner = view.findViewById(R.id.spinnerAdviceCategory);

        RecyclerView recycler = view.findViewById(R.id.recyclerAdvice);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        String[] labels = new String[CategoryUtils.LABELS.length + 1];
        labels[0] = "Toutes les categories";
        System.arraycopy(CategoryUtils.LABELS, 0, labels, 1, CategoryUtils.LABELS.length);

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, labels);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(spinnerAdapter);

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                loadAdvice(position == 0 ? null : CategoryUtils.VALUES[position - 1]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        return view;
    }

    private void loadAdvice(@Nullable String category) {
        txtStatus.setText("Chargement...");
        RetrofitClient.getApiService().getAdviceByCategory(category).enqueue(new Callback<List<AdviceItem>>() {
            @Override
            public void onResponse(Call<List<AdviceItem>> call, Response<List<AdviceItem>> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    adapter.setItems(response.body());
                    txtStatus.setText(response.body().isEmpty()
                            ? "Aucun conseil pour cette categorie."
                            : response.body().size() + " conseil(s)");
                } else {
                    txtStatus.setText("Erreur serveur (code " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<AdviceItem>> call, Throwable t) {
                if (!isAdded()) {
                    return;
                }
                txtStatus.setText("Serveur inaccessible, verifiez votre connexion");
            }
        });
    }
}
