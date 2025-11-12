package com.example.mycampuscompanion.ui.report;

import android.net.Uri;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.mycampuscompanion.R;
import com.example.mycampuscompanion.data.local.AppDatabase;   // ✅ bon package
import com.example.mycampuscompanion.data.report.Report;

import java.util.Date;
import java.util.concurrent.Executors;

public class ReportDetailFragment extends Fragment {

    private long reportId;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_report_detail, container, false);
    }

    @Override public void onViewCreated(@NonNull View v, @Nullable Bundle b) {
        super.onViewCreated(v, b);
        reportId = getArguments() != null ? getArguments().getLong("reportId", -1) : -1;
        if (reportId == -1) return;

        Executors.newSingleThreadExecutor().execute(() -> {
            Report r = AppDatabase.get(requireContext()).reportDao().getById(reportId);
            if (r == null) return;

            requireActivity().runOnUiThread(() -> {
                TextView tvTitle = v.findViewById(R.id.d_title);
                TextView tvMeta  = v.findViewById(R.id.d_meta);
                TextView tvCat   = v.findViewById(R.id.d_category);
                TextView tvDesc  = v.findViewById(R.id.d_desc);
                ImageView iv     = v.findViewById(R.id.d_image);
                VideoView vv     = v.findViewById(R.id.d_video);

                tvTitle.setText(r.title);
                String date = DateFormat.format("dd MMM yyyy • HH:mm", new Date(r.createdAt)).toString();
                String where = (r.lat != null && r.lng != null) ? (" • " + String.format("%.5f, %.5f", r.lat, r.lng)) : "";
                tvMeta.setText(date + where + (r.anonymous ? " • Anonyme" : ""));

                tvCat.setText(r.category);
                tvDesc.setText(r.description);

                if (r.mediaUri != null) {
                    if (r.isVideo) {
                        iv.setVisibility(View.GONE);
                        vv.setVisibility(View.VISIBLE);
                        vv.setVideoURI(Uri.parse(r.mediaUri));
                        vv.seekTo(300);
                        vv.start();
                    } else {
                        vv.setVisibility(View.GONE);
                        iv.setVisibility(View.VISIBLE);
                        iv.setImageURI(Uri.parse(r.mediaUri));
                    }
                } else {
                    vv.setVisibility(View.GONE);
                    iv.setVisibility(View.GONE);
                }
            });
        });
    }
}
