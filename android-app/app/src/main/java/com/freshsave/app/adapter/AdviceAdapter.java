package com.freshsave.app.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.freshsave.app.R;
import com.freshsave.app.model.AdviceItem;
import com.freshsave.app.util.CategoryUtils;

import java.util.ArrayList;
import java.util.List;

public class AdviceAdapter extends RecyclerView.Adapter<AdviceAdapter.AdviceViewHolder> {

    private final List<AdviceItem> items = new ArrayList<>();

    public void setItems(List<AdviceItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AdviceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_advice, parent, false);
        return new AdviceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AdviceViewHolder holder, int position) {
        AdviceItem advice = items.get(position);
        holder.txtCategory.setText(CategoryUtils.labelOf(advice.getFoodCategory()));
        holder.txtTitle.setText(advice.getTitle());
        holder.txtDescription.setText(advice.getDescription());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AdviceViewHolder extends RecyclerView.ViewHolder {
        final TextView txtCategory;
        final TextView txtTitle;
        final TextView txtDescription;

        AdviceViewHolder(@NonNull View itemView) {
            super(itemView);
            txtCategory = itemView.findViewById(R.id.txtAdviceCategory);
            txtTitle = itemView.findViewById(R.id.txtAdviceTitle);
            txtDescription = itemView.findViewById(R.id.txtAdviceDescription);
        }
    }
}
