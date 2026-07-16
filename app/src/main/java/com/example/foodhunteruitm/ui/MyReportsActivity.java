package com.example.foodhunteruitm.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.foodhunteruitm.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MyReportsActivity extends AppCompatActivity {

    private ImageView ivBack;
    private RecyclerView rvReports;
    private TextView tvNoReports;
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private List<CrowdReport> reportList;
    private ReportAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_reports);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        initViews();
        setupListeners();
        loadMyReports();
    }

    private void initViews() {
        ivBack = findViewById(R.id.ivBack);
        rvReports = findViewById(R.id.rvReports);
        tvNoReports = findViewById(R.id.tvNoReports);

        rvReports.setLayoutManager(new LinearLayoutManager(this));
        reportList = new ArrayList<>();
        adapter = new ReportAdapter(reportList);
        rvReports.setAdapter(adapter);
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> finish());
    }

    private void loadMyReports() {
        String userId = auth.getCurrentUser().getUid();
        Log.d("MyReports", "Loading reports for user: " + userId);

        firestore.collection("crowd_reports")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d("MyReports", "Found " + queryDocumentSnapshots.size() + " reports");

                    if (queryDocumentSnapshots.isEmpty()) {
                        tvNoReports.setVisibility(View.VISIBLE);
                        rvReports.setVisibility(View.GONE);
                        return;
                    }

                    tvNoReports.setVisibility(View.GONE);
                    rvReports.setVisibility(View.VISIBLE);
                    reportList.clear();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            CrowdReport report = new CrowdReport();
                            report.reportId = document.getString("reportId");
                            report.stallName = document.getString("stallName");
                            report.crowdLevel = document.getString("crowdLevel");
                            report.note = document.getString("note");

                            Object timestamp = document.get("timestamp");
                            if (timestamp instanceof com.google.firebase.Timestamp) {
                                report.timestamp = ((com.google.firebase.Timestamp) timestamp).toDate();
                            } else {
                                report.timestamp = new Date();
                            }

                            reportList.add(report);
                        } catch (Exception e) {
                            Log.e("MyReports", "Error parsing report: " + e.getMessage());
                        }
                    }

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Log.e("MyReports", "Failed to load reports: " + e.getMessage());
                    Toast.makeText(this, "Failed to load reports: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ============================================================
    // INNER CLASS: CrowdReport Model
    // ============================================================

    public static class CrowdReport {
        public String reportId;
        public String stallName;
        public String crowdLevel;
        public String note;
        public Date timestamp;
    }

    // ============================================================
    // INNER CLASS: ReportAdapter
    // ============================================================

    private class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.ViewHolder> {
        private List<CrowdReport> reports;

        public ReportAdapter(List<CrowdReport> reports) {
            this.reports = reports;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_report, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            CrowdReport report = reports.get(position);

            holder.tvStallName.setText(report.stallName != null ? report.stallName : "Unknown Stall");

            // Format crowd level with emoji
            String crowd = report.crowdLevel != null ? report.crowdLevel : "Unknown";
            String crowdDisplay = "";
            int color = 0;
            if ("low".equals(crowd)) {
                crowdDisplay = "🟢 Low Crowd";
                color = holder.itemView.getContext().getColor(android.R.color.holo_green_dark);
            } else if ("moderate".equals(crowd)) {
                crowdDisplay = "🟡 Moderate";
                color = holder.itemView.getContext().getColor(android.R.color.holo_orange_dark);
            } else if ("high".equals(crowd)) {
                crowdDisplay = "🔴 High Crowd";
                color = holder.itemView.getContext().getColor(android.R.color.holo_red_dark);
            } else {
                crowdDisplay = "⚪ " + crowd;
                color = holder.itemView.getContext().getColor(R.color.text_secondary);
            }
            holder.tvCrowdLevel.setText(crowdDisplay);
            holder.tvCrowdLevel.setTextColor(color);

            // Format time
            if (report.timestamp != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault());
                holder.tvTime.setText(sdf.format(report.timestamp));
            } else {
                holder.tvTime.setText("Just now");
            }

            // Note
            if (report.note != null && !report.note.isEmpty()) {
                holder.tvNote.setVisibility(View.VISIBLE);
                holder.tvNote.setText("📝 " + report.note);
            } else {
                holder.tvNote.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return reports.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvStallName, tvCrowdLevel, tvTime, tvNote;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvStallName = itemView.findViewById(R.id.tvStallName);
                tvCrowdLevel = itemView.findViewById(R.id.tvCrowdLevel);
                tvTime = itemView.findViewById(R.id.tvTime);
                tvNote = itemView.findViewById(R.id.tvNote);
            }
        }
    }
}