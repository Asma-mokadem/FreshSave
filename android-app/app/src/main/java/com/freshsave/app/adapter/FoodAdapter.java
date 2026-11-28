package com.freshsave.app.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.freshsave.app.R;
import com.freshsave.app.model.FoodItem;
import com.freshsave.app.util.CategoryUtils;

import java.util.ArrayList;
import java.util.List;

public class FoodAdapter extends RecyclerView.Adapter<FoodAdapter.FoodViewHolder> {

    public interface OnFoodActionListener {
        void onEdit(FoodItem food);

        void onDelete(FoodItem food);
    }

    private static final int GREEN = Color.parseColor("#2E7D32");
    private static final int ORANGE = Color.parseColor("#EF6C00");
    private static final int RED = Color.parseColor("#C62828");

    private final List<FoodItem> items = new ArrayList<>();
    private OnFoodActionListener listener;

    public void setListener(OnFoodActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<FoodItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FoodViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_food, parent, false);
        return new FoodViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FoodViewHolder holder, int position) {
        FoodItem food = items.get(position);
        long days = food.getDaysRemaining();

        int color;
        String daysText;
        if (days < 0) {
            color = RED;
            daysText = "Perime depuis " + Math.abs(days) + " jour(s)";
        } else if (days == 0) {
            color = ORANGE;
            daysText = "Expire aujourd'hui";
        } else if (days <= 3) {
            color = ORANGE;
            daysText = "Expire dans " + days + " jour(s)";
        } else {
            color = GREEN;
            daysText = "Expire dans " + days + " jours";
        }

        holder.txtName.setText(food.getName());
        holder.txtDetails.setText(CategoryUtils.labelOf(food.getCategory())
                + " - quantite : " + food.getQuantity()
                + " - " + food.getExpirationDate());
        holder.txtDays.setText(daysText);
        holder.txtDays.setTextColor(color);
        holder.viewBadge.setBackgroundColor(color);

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(food);
            }
        });
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(food);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class FoodViewHolder extends RecyclerView.ViewHolder {
        final View viewBadge;
        final TextView txtName;
        final TextView txtDetails;
        final TextView txtDays;
        final Button btnEdit;
        final Button btnDelete;

        FoodViewHolder(@NonNull View itemView) {
            super(itemView);
            viewBadge = itemView.findViewById(R.id.viewBadge);
            txtName = itemView.findViewById(R.id.txtName);
            txtDetails = itemView.findViewById(R.id.txtDetails);
            txtDays = itemView.findViewById(R.id.txtDays);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
