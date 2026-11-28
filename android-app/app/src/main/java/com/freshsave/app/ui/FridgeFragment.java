package com.freshsave.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.freshsave.app.R;
import com.freshsave.app.adapter.FoodAdapter;
import com.freshsave.app.model.FoodItem;
import com.freshsave.app.network.RetrofitClient;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FridgeFragment extends Fragment {

    private final FoodAdapter adapter = new FoodAdapter();
    private TextView txtStatus;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_fridge, container, false);

        txtStatus = view.findViewById(R.id.txtStatus);
        RecyclerView recycler = view.findViewById(R.id.recyclerFoods);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        adapter.setListener(new FoodAdapter.OnFoodActionListener() {
            @Override
            public void onEdit(FoodItem food) {
                Intent intent = new Intent(requireContext(), AddFoodActivity.class);
                intent.putExtra(AddFoodActivity.EXTRA_ID, food.getId());
                intent.putExtra(AddFoodActivity.EXTRA_NAME, food.getName());
                intent.putExtra(AddFoodActivity.EXTRA_CATEGORY, food.getCategory());
                intent.putExtra(AddFoodActivity.EXTRA_QUANTITY, food.getQuantity());
                intent.putExtra(AddFoodActivity.EXTRA_DATE, food.getExpirationDate());
                startActivity(intent);
            }

            @Override
            public void onDelete(FoodItem food) {
                confirmDelete(food);
            }
        });

        FloatingActionButton fab = view.findViewById(R.id.fabAdd);
        fab.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddFoodActivity.class)));
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadFoods();
    }

    private void confirmDelete(FoodItem food) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Supprimer l'aliment")
                .setMessage("Supprimer definitivement \"" + food.getName() + "\" ?")
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Supprimer", (dialog, which) -> deleteFood(food))
                .show();
    }

    private void deleteFood(FoodItem food) {
        RetrofitClient.getApiService().deleteFood(food.getId()).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Aliment supprime", Toast.LENGTH_SHORT).show();
                } else if (response.code() == 404) {
                    Toast.makeText(requireContext(), "Aliment deja supprime", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(),
                            "Erreur serveur (code " + response.code() + ")", Toast.LENGTH_LONG).show();
                }
                loadFoods();
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (!isAdded()) {
                    return;
                }
                Toast.makeText(requireContext(),
                        "Serveur inaccessible, verifiez votre connexion", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadFoods() {
        txtStatus.setText("Chargement...");
        RetrofitClient.getApiService().getAllFoods().enqueue(new Callback<List<FoodItem>>() {
            @Override
            public void onResponse(Call<List<FoodItem>> call, Response<List<FoodItem>> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    adapter.setItems(response.body());
                    txtStatus.setText(response.body().isEmpty()
                            ? "Votre refrigerateur est vide. Appuyez sur + pour ajouter un aliment."
                            : response.body().size() + " aliment(s), tries par date d'expiration");
                } else {
                    txtStatus.setText("Erreur serveur (code " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(Call<List<FoodItem>> call, Throwable t) {
                if (!isAdded()) {
                    return;
                }
                txtStatus.setText("Serveur inaccessible, verifiez votre connexion");
            }
        });
    }
}
