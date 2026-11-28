package com.freshsave.app.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.freshsave.app.R;
import com.freshsave.app.model.AdviceItem;
import com.freshsave.app.model.FoodRequest;
import com.freshsave.app.model.FoodResponse;
import com.freshsave.app.network.RetrofitClient;
import com.freshsave.app.util.CategoryUtils;
import com.google.android.material.snackbar.Snackbar;

import java.util.Calendar;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AddFoodActivity extends AppCompatActivity {

    private EditText editName;
    private EditText editQuantity;
    private Spinner spinnerCategory;
    private Button btnPickDate;
    private Button btnSave;
    private String selectedDate = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_food);

        editName = findViewById(R.id.editName);
        editQuantity = findViewById(R.id.editQuantity);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        btnPickDate = findViewById(R.id.btnPickDate);
        btnSave = findViewById(R.id.btnSave);
        Button btnCancel = findViewById(R.id.btnCancel);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, CategoryUtils.LABELS);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        btnPickDate.setOnClickListener(v -> showDatePicker());
        btnSave.setOnClickListener(v -> saveFood());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void showDatePicker() {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) -> {
            selectedDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day);
            btnPickDate.setText("Date d'expiration : " + selectedDate);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void saveFood() {
        String name = editName.getText().toString().trim();
        if (name.length() < 2) {
            editName.setError("Le nom doit contenir au moins 2 caracteres");
            return;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(editQuantity.getText().toString().trim());
        } catch (NumberFormatException e) {
            editQuantity.setError("Quantite invalide");
            return;
        }
        if (quantity <= 0) {
            editQuantity.setError("La quantite doit etre superieure a 0");
            return;
        }

        if (selectedDate == null) {
            showMessage("Choisissez une date d'expiration");
            return;
        }

        String category = CategoryUtils.VALUES[spinnerCategory.getSelectedItemPosition()];
        FoodRequest request = new FoodRequest(name, category, quantity, selectedDate);

        btnSave.setEnabled(false);
        btnSave.setText("Envoi en cours...");

        RetrofitClient.getApiService().createFood(request).enqueue(new Callback<FoodResponse>() {
            @Override
            public void onResponse(@NonNull Call<FoodResponse> call, @NonNull Response<FoodResponse> response) {
                resetSaveButton();
                if (response.isSuccessful() && response.body() != null) {
                    showResultDialog(response.body());
                } else if (response.code() == 400) {
                    showMessage("Donnees refusees par le serveur (400)");
                } else {
                    showMessage("Erreur serveur (code " + response.code() + ")");
                }
            }

            @Override
            public void onFailure(@NonNull Call<FoodResponse> call, @NonNull Throwable t) {
                resetSaveButton();
                showMessage("Serveur inaccessible, verifiez votre connexion");
            }
        });
    }

    private void resetSaveButton() {
        btnSave.setEnabled(true);
        btnSave.setText("Enregistrer");
    }

    private void showMessage(String text) {
        Snackbar.make(findViewById(R.id.addRoot), text, Snackbar.LENGTH_LONG).show();
    }

    private void showResultDialog(FoodResponse body) {
        StringBuilder message = new StringBuilder(alertMessage(body.getAlertStatus()));
        if (body.getAdvice() != null && !body.getAdvice().isEmpty()) {
            AdviceItem advice = body.getAdvice().get(0);
            message.append("\n\nConseil : ").append(advice.getTitle())
                    .append("\n").append(advice.getDescription());
        }
        new AlertDialog.Builder(this)
                .setTitle("Aliment ajoute")
                .setMessage(message.toString())
                .setCancelable(false)
                .setPositiveButton("OK", (dialog, which) -> finish())
                .show();
    }

    private String alertMessage(String status) {
        if (status == null) {
            return "Statut d'alerte inconnu.";
        }
        switch (status) {
            case "CREATED":
                return "Une alerte de peremption a ete creee.";
            case "DUPLICATE_PREVENTED":
                return "Une alerte existe deja pour cet aliment.";
            case "NOT_REQUIRED":
                return "Aucune alerte necessaire (expiration lointaine).";
            case "RETRY_SCHEDULED":
                return "Service d'alertes indisponible : l'alerte sera creee plus tard.";
            default:
                return "Statut d'alerte : " + status;
        }
    }
}
