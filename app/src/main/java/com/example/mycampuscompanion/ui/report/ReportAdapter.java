package com.example.mycampuscompanion.ui.report;

import android.net.Uri;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mycampuscompanion.R;
import com.example.mycampuscompanion.data.report.Report;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.VH> {

    public static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSub, tvCategory;
        ImageView ivThumb, ivType;
        View root;

        public VH(@NonNull View v) {
            super(v);
            root = v;
            tvTitle = v.findViewById(R.id.item_title);
            tvSub = v.findViewById(R.id.item_sub);
            tvCategory = v.findViewById(R.id.item_category);
            ivThumb = v.findViewById(R.id.item_thumb);
            ivType = v.findViewById(R.id.item_type);
        }
    }

    private final List<Report> data = new ArrayList<>();

    public void submit(List<Report> list) {
        data.clear();
        if (list != null) data.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_report, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Report r = data.get(position);
        h.tvTitle.setText(r.title);
        String date = DateFormat.format("dd MMM yyyy • HH:mm", new Date(r.createdAt)).toString();
        String loc = (r.lat != null && r.lng != null) ? (" • " + String.format("%.5f, %.5f", r.lat, r.lng)) : "";
        h.tvSub.setText(date + loc);
        h.tvCategory.setText(r.category);

        h.ivType.setImageResource(r.isVideo ? R.drawable.ic_video : R.drawable.ic_photo);

        if (r.mediaUri != null && !r.isVideo) {
            h.ivThumb.setImageURI(Uri.parse(r.mediaUri));
        } else {
            h.ivThumb.setImageResource(R.drawable.ic_report);
        }

        h.root.setOnClickListener(v -> {
            NavController nav = Navigation.findNavController(v);
            android.os.Bundle b = new android.os.Bundle();
            b.putLong("reportId", r.id);
            nav.navigate(R.id.nav_report_detail, b);
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }
}
