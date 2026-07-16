package com.example.foodhunteruitm.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.NotificationItem;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    private List<NotificationItem> notifications;

    public NotificationAdapter(List<NotificationItem> notifications) {
        this.notifications = notifications;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        NotificationItem item = notifications.get(position);

        holder.tvTitle.setText(item.getTitle());
        holder.tvTime.setText(item.getTime());

        // Set type badge and icon
        String type = item.getType();
        if ("crowd".equals(type)) {
            holder.tvType.setText("Crowd Alert");
            holder.tvType.setBackgroundResource(R.drawable.type_badge_crowd);
            holder.tvType.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.orange_gold));
            holder.llIcon.setBackgroundResource(R.drawable.type_badge_crowd);
            holder.ivIcon.setImageResource(R.drawable.ic_users);
        } else if ("location".equals(type)) {
            holder.tvType.setText("New Location");
            holder.tvType.setBackgroundResource(R.drawable.type_badge_location);
            holder.tvType.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.primary));
            holder.llIcon.setBackgroundResource(R.drawable.type_badge_location);
            holder.ivIcon.setImageResource(R.drawable.ic_map_pin);
        } else if ("review".equals(type)) {
            holder.tvType.setText("Review");
            holder.tvType.setBackgroundResource(R.drawable.type_badge_review);
            holder.tvType.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.menu_blue));
            holder.llIcon.setBackgroundResource(R.drawable.type_badge_review);
            holder.ivIcon.setImageResource(R.drawable.ic_star);
        }

        // Unread dot
        holder.viewUnreadDot.setVisibility(item.isRead() ? View.GONE : View.VISIBLE);

        // Left border color based on type
        if (item.isRead()) {
            holder.itemView.setBackgroundResource(R.drawable.notification_item_bg);
        } else {
            // For unread, we need a colored left border
            // We'll handle this with a custom drawable or programmatically
        }
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    public void updateList(List<NotificationItem> newList) {
        this.notifications = newList;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvType, tvTime;
        ImageView ivIcon;
        LinearLayout llIcon;
        View viewUnreadDot;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvNotificationTitle);
            tvType = itemView.findViewById(R.id.tvNotificationType);
            tvTime = itemView.findViewById(R.id.tvNotificationTime);
            ivIcon = itemView.findViewById(R.id.ivNotificationIcon);
            llIcon = itemView.findViewById(R.id.llIconContainer);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
        }
    }
}