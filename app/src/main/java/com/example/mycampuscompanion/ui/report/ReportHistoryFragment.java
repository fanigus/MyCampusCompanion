package com.example.mycampuscompanion.ui.report;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mycampuscompanion.R;
import com.example.mycampuscompanion.data.local.AppDatabase;       // ✅ bon package
import com.example.mycampuscompanion.data.report.Report;
import com.example.mycampuscompanion.data.report.ReportDao;

import java.util.List;
import java.util.concurrent.Executors;

public class ReportHistoryFragment extends Fragment {

    private ReportAdapter adapter;
    private ProgressBar progress;
    private TextView empty;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_report_history, container, false);
    }

    @Override public void onViewCreated(@NonNull View v, @Nullable Bundle b) {
        super.onViewCreated(v, b);
        RecyclerView rv = v.findViewById(R.id.rv_reports);
        progress = v.findViewById(R.id.progress);
        empty = v.findViewById(R.id.tv_empty);

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ReportAdapter();
        rv.setAdapter(adapter);

        loadData();
    }

    private void loadData() {
        progress.setVisibility(View.VISIBLE);
        empty.setVisibility(View.GONE);

        Executors.newSingleThreadExecutor().execute(() -> {
            ReportDao dao = AppDatabase.get(requireContext()).reportDao();
            List<Report> list = dao.listAll();
            requireActivity().runOnUiThread(() -> {
                progress.setVisibility(View.GONE);
                adapter.submit(list);
                empty.setVisibility((list == null || list.isEmpty()) ? View.VISIBLE : View.GONE);
            });
        });
    }
}
