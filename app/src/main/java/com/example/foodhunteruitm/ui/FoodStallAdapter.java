package com.example.foodhunteruitm.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.FoodStallItem;

import java.util.List;

public class FoodStallAdapter extends RecyclerView.Adapter<FoodStallAdapter.ViewHolder> {

    private List<FoodStallItem> stalls;
    private OnStallClickListener listener;

    public interface OnStallClickListener {
        void onStallClick(FoodStallItem stall);
    }

    public FoodStallAdapter(List<FoodStallItem> stalls, OnStallClickListener listener) {
        this.stalls = stalls;
        this.listener = listener;
    }

    public void updateStalls(List<FoodStallItem> newStalls) {
        this.stalls = newStalls;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_food_stall, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FoodStallItem stall = stalls.get(position);
        Context context = holder.itemView.getContext();

        holder.tvName.setText(stall.getName());
        holder.tvLocation.setText(stall.getLocation() + " · " + stall.getDistance());

        // ✅ Show rating WITHOUT review count
        double rating = stall.getRating();
        if (rating > 0) {
            holder.tvRating.setText("★ " + String.format("%.1f", rating));
        } else {
            holder.tvRating.setText("No reviews");
        }

        holder.tvPrice.setText(stall.getPrice());

        // ✅ Dynamically check if open
        boolean isOpen = stall.isOpen();
        if (isOpen) {
            holder.tvOpenStatus.setText("Open now");
            holder.tvOpenStatus.setBackgroundResource(R.drawable.open_status_bg);
            holder.tvOpenStatus.setTextColor(ContextCompat.getColor(context, android.R.color.holo_green_dark));
        } else {
            holder.tvOpenStatus.setText("Closed");
            holder.tvOpenStatus.setBackgroundResource(R.drawable.closed_status_bg);
            holder.tvOpenStatus.setTextColor(ContextCompat.getColor(context, android.R.color.holo_red_dark));
        }

        String crowd = stall.getCrowd();
        if ("low".equals(crowd)) {
            holder.tvCrowdBadge.setText("● Low Crowd");
            holder.tvCrowdBadge.setTextColor(ContextCompat.getColor(context, android.R.color.holo_green_dark));
            holder.tvCrowdBadge.setBackgroundResource(R.drawable.crowd_badge_low);
        } else if ("moderate".equals(crowd)) {
            holder.tvCrowdBadge.setText("● Moderate");
            holder.tvCrowdBadge.setTextColor(ContextCompat.getColor(context, android.R.color.holo_orange_dark));
            holder.tvCrowdBadge.setBackgroundResource(R.drawable.crowd_badge_moderate);
        } else if ("high".equals(crowd)) {
            holder.tvCrowdBadge.setText("● High Crowd");
            holder.tvCrowdBadge.setTextColor(ContextCompat.getColor(context, android.R.color.holo_red_dark));
            holder.tvCrowdBadge.setBackgroundResource(R.drawable.crowd_badge_high);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onStallClick(stall);
            }
        });
    }

    @Override
    public int getItemCount() {
        return stalls != null ? stalls.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvLocation, tvRating, tvCrowdBadge, tvPrice, tvOpenStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvStallName);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvRating = itemView.findViewById(R.id.tvRating);
            tvCrowdBadge = itemView.findViewById(R.id.tvCrowdBadge);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvOpenStatus = itemView.findViewById(R.id.tvOpenStatus);
        }
    }
}