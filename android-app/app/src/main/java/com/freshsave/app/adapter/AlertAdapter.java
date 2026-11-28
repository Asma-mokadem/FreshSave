package com.freshsave.app.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.freshsave.app.R;
import com.freshsave.app.model.AlertItem;

import java.util.ArrayList;
import java.util.List;

public class AlertAdapter extends RecyclerView.Adapter<AlertAdapter.AlertViewHolder> {

    private static final int ORANGE = Color.parseColor("#EF6C00");
    private static final int GREEN = Color.parseColor("#2E7D32");
    private static final int GREY = Color.parseColor("#757575");

    private final List<AlertItem> items = new ArrayList<>();

    public void setItems(List<AlertItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AlertViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_alert, parent, false);
        return new AlertViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AlertViewHolder holder, int position) {
        AlertItem alert = items.get(position);
        String status = alert.getStatus() == null ? "" : alert.getStatus();

        int color;
        String statusText;
        switch (status) {
            case "PENDING":
                color = ORANGE;
                statusText = "Statut : en attente";
                break;
            case "ACKNOWLEDGED":
                color = GREEN;
                statusText = "Statut : pris en compte";
                break;
            case "EXPIRED":
                color = GREY;
                statusText = "Statut : expiree";
                break;
            default:
                color = GREY;
                statusText = "Statut : " + status;
        }

        holder.txtFood.setText(alert.getFoodName());
        holder.txtMessage.setText(alert.getMessage());
        holder.txtDate.setText("Date d'expiration : " + alert.getExpirationDate());
        holder.txtStatus.setText(statusText);
        holder.txtStatus.setTextColor(color);
        holder.viewBadge.setBackgroundColor(color);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AlertViewHolder extends RecyclerView.ViewHolder {
        final View viewBadge;
        final TextView txtFood;
        final TextView txtMessage;
        final TextView txtDate;
        final TextView txtStatus;

        AlertViewHolder(@NonNull View itemView) {
            super(itemView);
            viewBadge = itemView.findViewById(R.id.viewAlertBadge);
            txtFood = itemView.findViewById(R.id.txtAlertFood);
            txtMessage = itemView.findViewById(R.id.txtAlertMessage);
            txtDate = itemView.findViewById(R.id.txtAlertDate);
            txtStatus = itemView.findViewById(R.id.txtAlertStatus);
        }
    }
}
