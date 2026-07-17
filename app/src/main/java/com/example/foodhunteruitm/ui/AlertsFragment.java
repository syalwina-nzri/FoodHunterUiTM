package com.example.foodhunteruitm.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.foodhunteruitm.R;
import com.example.foodhunteruitm.models.NotificationItem;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AlertsFragment extends Fragment {

    private static final String TAG = "AlertsFragment";

    // ===== VIEWS =====
    private TextView tvSubtitle, tvMarkAllRead;
    private TextView tabAll, tabCrowd, tabLocations, tabReviews;
    private RecyclerView rvNotifications;
    private NotificationAdapter adapter;
    private List<NotificationItem> allNotifications;
    private List<NotificationItem> filteredNotifications;
    private String currentTab = "All";

    // ===== FIREBASE =====
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private ListenerRegistration crowdReportsListener;
    private ListenerRegistration reviewsListener;
    private ListenerRegistration newStallsListener;
    private String currentUserId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_alerts, container, false);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            currentUserId = user.getUid();
        }

        initViews(view);
        setupRecyclerView();
        setupListeners();

        startListeningForNotifications();

        return view;
    }

    private void initViews(View view) {
        tvSubtitle = view.findViewById(R.id.tvSubtitle);
        tvMarkAllRead = view.findViewById(R.id.tvMarkAllRead);

        tabAll = view.findViewById(R.id.tabAll);
        tabCrowd = view.findViewById(R.id.tabCrowd);
        tabLocations = view.findViewById(R.id.tabLocations);
        tabReviews = view.findViewById(R.id.tabReviews);

        rvNotifications = view.findViewById(R.id.rvNotifications);
    }

    private void setupRecyclerView() {
        allNotifications = new ArrayList<>();
        filteredNotifications = new ArrayList<>();
        adapter = new NotificationAdapter(filteredNotifications);
        rvNotifications.setLayoutManager(new LinearLayoutManager(getContext()));
        rvNotifications.setAdapter(adapter);
    }

    private void setupListeners() {
        tvMarkAllRead.setOnClickListener(v -> {
            for (NotificationItem item : allNotifications) {
                item.setRead(true);
            }
            filterNotifications(currentTab);
            updateSubtitle();
            tvMarkAllRead.setVisibility(View.GONE);
        });

        tabAll.setOnClickListener(v -> selectTab(tabAll, "All"));
        tabCrowd.setOnClickListener(v -> selectTab(tabCrowd, "Crowd"));
        tabLocations.setOnClickListener(v -> selectTab(tabLocations, "Locations"));
        tabReviews.setOnClickListener(v -> selectTab(tabReviews, "Reviews"));
    }

    private void selectTab(TextView selectedTab, String tabName) {
        resetTabs();

        selectedTab.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary));
        selectedTab.setBackgroundResource(R.drawable.tab_indicator_selected);

        currentTab = tabName;
        filterNotifications(tabName);
        updateSubtitle();
    }

    private void resetTabs() {
        TextView[] tabs = {tabAll, tabCrowd, tabLocations, tabReviews};
        for (TextView tab : tabs) {
            tab.setTextColor(ContextCompat.getColor(requireContext(), R.color.tab_inactive));
            tab.setBackgroundResource(R.drawable.tab_indicator_normal);
        }
    }

    private void filterNotifications(String tab) {
        filteredNotifications.clear();

        for (NotificationItem item : allNotifications) {
            if ("All".equals(tab)) {
                filteredNotifications.add(item);
            } else if ("Crowd".equals(tab) && "crowd".equals(item.getType())) {
                filteredNotifications.add(item);
            } else if ("Locations".equals(tab) && "location".equals(item.getType())) {
                filteredNotifications.add(item);
            } else if ("Reviews".equals(tab) && "review".equals(item.getType())) {
                filteredNotifications.add(item);
            }
        }

        adapter.updateList(filteredNotifications);
        updateSubtitle();
    }

    private void updateSubtitle() {
        int unreadCount = 0;
        for (NotificationItem item : allNotifications) {
            if (!item.isRead()) {
                unreadCount++;
            }
        }

        if (unreadCount > 0) {
            tvSubtitle.setText(unreadCount + " new alerts");
            tvMarkAllRead.setVisibility(View.VISIBLE);
        } else {
            tvSubtitle.setText(allNotifications.isEmpty() ? "No notifications" : "All caught up");
            tvMarkAllRead.setVisibility(View.GONE);
        }
    }

    // ============================================================
    // ✅ CHECK NOTIFICATION PREFERENCE
    // ============================================================

    private boolean isNotificationTypeEnabled(String type) {
        if (getContext() == null) return false;

        SharedPreferences prefs = requireContext().getSharedPreferences("NotificationSettings", Context.MODE_PRIVATE);

        switch (type) {
            case "crowd":
                return prefs.getBoolean("crowd_alerts", false);
            case "location":
                return prefs.getBoolean("new_locations", false);
            case "review":
                return prefs.getBoolean("review_notifications", false);
            default:
                return false;
        }
    }

    // ============================================================
    // ✅ SORT AND UPDATE UI (NEWEST FIRST)
    // ============================================================

    private void sortAndUpdateUI() {
        if (getActivity() == null) return;

        // ✅ Sort all notifications by timestamp descending (newest first)
        Collections.sort(allNotifications, new Comparator<NotificationItem>() {
            @Override
            public int compare(NotificationItem o1, NotificationItem o2) {
                Date t1 = o1.getTimestamp();
                Date t2 = o2.getTimestamp();
                if (t1 == null && t2 == null) return 0;
                if (t1 == null) return 1;
                if (t2 == null) return -1;
                return t2.compareTo(t1); // descending
            }
        });

        getActivity().runOnUiThread(() -> {
            filterNotifications(currentTab);
            updateSubtitle();
        });
    }

    // ============================================================
    // ✅ START REAL-TIME LISTENERS
    // ============================================================

    private void startListeningForNotifications() {
        if (currentUserId == null) {
            Log.e(TAG, "User not logged in");
            loadSampleNotifications();
            return;
        }

        tvSubtitle.setText("Loading notifications...");

        // ✅ 1. Listen for crowd reports
        crowdReportsListener = firestore.collection("crowd_reports")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener((queryDocumentSnapshots, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Crowd reports listen failed: " + e.getMessage());
                        return;
                    }

                    if (queryDocumentSnapshots != null) {
                        if (!isNotificationTypeEnabled("crowd")) {
                            allNotifications.removeIf(item -> "crowd".equals(item.getType()));
                            sortAndUpdateUI();
                            return;
                        }

                        allNotifications.removeIf(item -> "crowd".equals(item.getType()));

                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            try {
                                String stallName = document.getString("stallName");
                                String crowdLevel = document.getString("crowdLevel");
                                String reportedBy = document.getString("userName");
                                Date timestamp = document.getDate("timestamp");
                                String reportId = document.getId();

                                if (stallName == null || crowdLevel == null) continue;

                                String message = "📍 " + stallName + " is now " + crowdLevel + " crowd";
                                if (reportedBy != null && !reportedBy.isEmpty()) {
                                    message += " (by " + reportedBy + ")";
                                }

                                boolean exists = false;
                                for (NotificationItem item : allNotifications) {
                                    if (item.getId() != null && item.getId().equals(reportId) && "crowd".equals(item.getType())) {
                                        exists = true;
                                        break;
                                    }
                                }

                                if (!exists) {
                                    NotificationItem item = new NotificationItem(
                                            reportId,
                                            message,
                                            "crowd",
                                            formatTime(timestamp),
                                            timestamp,
                                            false
                                    );
                                    allNotifications.add(item);
                                }

                            } catch (Exception ex) {
                                Log.e(TAG, "Error parsing crowd report: " + ex.getMessage());
                            }
                        }
                        sortAndUpdateUI();
                    }
                });

        // ✅ 2. Listen for reviews
        reviewsListener = firestore.collection("reviews")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener((queryDocumentSnapshots, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Reviews listen failed: " + e.getMessage());
                        return;
                    }

                    if (queryDocumentSnapshots != null) {
                        if (!isNotificationTypeEnabled("review")) {
                            allNotifications.removeIf(item -> "review".equals(item.getType()));
                            sortAndUpdateUI();
                            return;
                        }

                        allNotifications.removeIf(item -> "review".equals(item.getType()));

                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            try {
                                String stallName = document.getString("stallName");
                                String userName = document.getString("userName");
                                Long ratingLong = document.getLong("rating");
                                Date timestamp = document.getDate("timestamp");
                                String reviewId = document.getId();

                                if (stallName == null || stallName.isEmpty()) {
                                    stallName = "a stall";
                                }
                                if (userName == null || userName.isEmpty()) {
                                    userName = "Someone";
                                }

                                int rating = ratingLong != null ? ratingLong.intValue() : 0;
                                String message = "⭐ " + userName + " rated " + stallName + " " + rating + " stars";

                                boolean exists = false;
                                for (NotificationItem item : allNotifications) {
                                    if (item.getId() != null && item.getId().equals(reviewId) && "review".equals(item.getType())) {
                                        exists = true;
                                        break;
                                    }
                                }

                                if (!exists) {
                                    NotificationItem item = new NotificationItem(
                                            reviewId,
                                            message,
                                            "review",
                                            formatTime(timestamp),
                                            timestamp,
                                            false
                                    );
                                    allNotifications.add(item);
                                }

                            } catch (Exception ex) {
                                Log.e(TAG, "Error parsing review: " + ex.getMessage());
                            }
                        }
                        sortAndUpdateUI();
                    }
                });

        // ✅ 3. Listen for new stalls
        newStallsListener = firestore.collection("food_stalls")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(30)
                .addSnapshotListener((queryDocumentSnapshots, e) -> {
                    if (e != null) {
                        Log.e(TAG, "New stalls listen failed: " + e.getMessage());
                        return;
                    }

                    if (queryDocumentSnapshots != null) {
                        if (!isNotificationTypeEnabled("location")) {
                            allNotifications.removeIf(item -> "location".equals(item.getType()));
                            sortAndUpdateUI();
                            return;
                        }

                        allNotifications.removeIf(item -> "location".equals(item.getType()));

                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            try {
                                String stallName = document.getString("stallName");
                                String addedBy = document.getString("addedBy");
                                Date timestamp = document.getDate("timestamp");
                                String stallId = document.getId();

                                if (stallName == null) continue;

                                if (addedBy != null && addedBy.equals(currentUserId)) {
                                    continue;
                                }

                                String message = "🆕 New location added: " + stallName;

                                boolean exists = false;
                                for (NotificationItem item : allNotifications) {
                                    if (item.getId() != null && item.getId().equals(stallId) && "location".equals(item.getType())) {
                                        exists = true;
                                        break;
                                    }
                                }

                                if (!exists) {
                                    NotificationItem item = new NotificationItem(
                                            stallId,
                                            message,
                                            "location",
                                            formatTime(timestamp),
                                            timestamp,
                                            false
                                    );
                                    allNotifications.add(item);
                                }

                            } catch (Exception ex) {
                                Log.e(TAG, "Error parsing stall: " + ex.getMessage());
                            }
                        }
                        sortAndUpdateUI();
                    }
                });
    }

    // ============================================================
    // ✅ FORMAT TIME
    // ============================================================

    private String formatTime(Date timestamp) {
        if (timestamp == null) return "Just now";

        long diff = System.currentTimeMillis() - timestamp.getTime();
        if (diff < 60000) {
            return "Just now";
        } else if (diff < 3600000) {
            return (diff / 60000) + "m ago";
        } else if (diff < 86400000) {
            return (diff / 3600000) + "h ago";
        } else if (diff < 604800000) {
            return (diff / 86400000) + "d ago";
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("d MMM", Locale.getDefault());
            return sdf.format(timestamp);
        }
    }

    // ============================================================
    // ✅ SAMPLE NOTIFICATIONS (Fallback)
    // ============================================================

    private void loadSampleNotifications() {
        allNotifications.clear();
        Date now = new Date();
        // For sample, we'll use dummy timestamps
        allNotifications.add(new NotificationItem("1", "📍 Warung Kak Ina is now Low Crowd", "crowd", "2h ago", new Date(now.getTime() - 7200000), false));
        allNotifications.add(new NotificationItem("2", "⭐ User rated Cafe Kolej Melati 4 stars", "review", "3h ago", new Date(now.getTime() - 10800000), false));
        allNotifications.add(new NotificationItem("3", "🆕 New location added: Station Mee Goreng", "location", "5h ago", new Date(now.getTime() - 18000000), true));
        allNotifications.add(new NotificationItem("4", "📍 Cafe Kolej Melati is now High Crowd", "crowd", "1d ago", new Date(now.getTime() - 86400000), true));

        sortAndUpdateUI();
    }

    // ============================================================
    // ✅ CLEANUP LISTENERS
    // ============================================================

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (crowdReportsListener != null) {
            crowdReportsListener.remove();
            crowdReportsListener = null;
        }
        if (reviewsListener != null) {
            reviewsListener.remove();
            reviewsListener = null;
        }
        if (newStallsListener != null) {
            newStallsListener.remove();
            newStallsListener = null;
        }
    }

    // ============================================================
    // ✅ INNER ADAPTER CLASS
    // ============================================================

    private class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

        private List<NotificationItem> notifications;

        public NotificationAdapter(List<NotificationItem> notifications) {
            this.notifications = notifications;
        }

        public void updateList(List<NotificationItem> newList) {
            this.notifications = newList;
            notifyDataSetChanged();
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
            holder.tvType.setText(getTypeDisplayText(item.getType()));
            holder.tvTime.setText(item.getTime());

            // Set type badge color
            String type = item.getType();
            if ("crowd".equals(type)) {
                holder.tvType.setBackgroundResource(R.drawable.type_badge_crowd);
                holder.tvType.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.orange_gold));
                holder.ivIcon.setImageResource(R.drawable.ic_users);
                holder.llIcon.setBackgroundResource(R.drawable.type_badge_crowd);
            } else if ("location".equals(type)) {
                holder.tvType.setBackgroundResource(R.drawable.type_badge_location);
                holder.tvType.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.primary));
                holder.ivIcon.setImageResource(R.drawable.ic_map_pin);
                holder.llIcon.setBackgroundResource(R.drawable.type_badge_location);
            } else if ("review".equals(type)) {
                holder.tvType.setBackgroundResource(R.drawable.type_badge_review);
                holder.tvType.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.menu_blue));
                holder.ivIcon.setImageResource(R.drawable.ic_star);
                holder.llIcon.setBackgroundResource(R.drawable.type_badge_review);
            } else {
                holder.tvType.setBackgroundResource(R.drawable.type_badge_crowd);
                holder.tvType.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
                holder.ivIcon.setImageResource(R.drawable.ic_bell);
                holder.llIcon.setBackgroundResource(R.drawable.notification_icon_bg);
            }

            // Unread dot
            holder.viewUnreadDot.setVisibility(item.isRead() ? View.GONE : View.VISIBLE);

            // Set background based on read status
            if (!item.isRead()) {
                holder.itemView.setBackgroundColor(
                        ContextCompat.getColor(holder.itemView.getContext(), R.color.notification_unread)
                );
            } else {
                holder.itemView.setBackgroundColor(
                        ContextCompat.getColor(holder.itemView.getContext(), android.R.color.transparent)
                );
            }
        }

        private String getTypeDisplayText(String type) {
            if ("crowd".equals(type)) {
                return "Crowd Alert";
            } else if ("location".equals(type)) {
                return "New Location";
            } else if ("review".equals(type)) {
                return "Review";
            }
            return "Notification";
        }

        @Override
        public int getItemCount() {
            return notifications != null ? notifications.size() : 0;
        }

        class ViewHolder extends RecyclerView.ViewHolder {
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
}