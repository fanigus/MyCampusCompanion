package com.example.mycampuscompanion.ui.news;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.example.mycampuscompanion.R;
import com.example.mycampuscompanion.data.NewsRepository;
import com.example.mycampuscompanion.data.local.entity.News;
import com.google.android.material.card.MaterialCardView;

import java.util.Objects;

public class NewsFragment extends Fragment {

    private SwipeRefreshLayout swipe;
    private RecyclerView recycler;
    private TextView empty, error;
    private NewsAdapter adapter;
    private NewsRepository repo;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_news, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle b) {
        super.onViewCreated(v, b);
        swipe = v.findViewById(R.id.swipe);
        recycler = v.findViewById(R.id.recycler);
        empty = v.findViewById(R.id.empty);
        error = v.findViewById(R.id.error);

        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new NewsAdapter();
        recycler.setAdapter(adapter);

        repo = new NewsRepository(requireContext());

        // Observe DB
        repo.observeNews().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            boolean isEmpty = (list == null || list.isEmpty());
            empty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        });

        // Pull-to-refresh
        swipe.setOnRefreshListener(() ->
                repo.refreshAsync((ok, err) -> {
                    if (!ok) {
                        error.setVisibility(View.VISIBLE);
                        error.setText(err == null ? "Erreur inconnue" : err);
                    } else {
                        error.setVisibility(View.GONE);
                    }
                    if (swipe != null) swipe.post(() -> swipe.setRefreshing(false));
                })
        );

        // Auto-refresh au premier affichage
        swipe.setRefreshing(true);
        swipe.post(() -> swipe.setRefreshing(true));
        repo.refreshAsync((ok, err) -> {
            if (!ok) {
                error.setVisibility(View.VISIBLE);
                error.setText(err == null ? "Erreur inconnue" : err);
            } else {
                error.setVisibility(View.GONE);
            }
            if (swipe != null) swipe.post(() -> swipe.setRefreshing(false));
        });
    }

    // ===== Adapter =====
    static class NewsAdapter extends ListAdapter<News, NewsAdapter.VH> {
        protected NewsAdapter() {
            super(new DiffUtil.ItemCallback<News>() {
                @Override public boolean areItemsTheSame(@NonNull News a, @NonNull News b) {
                    // Pas d'ID stable : on compare (title + publishedAt)
                    return Objects.equals(a.title, b.title)
                            && Objects.equals(a.publishedAt, b.publishedAt);
                }
                @Override public boolean areContentsTheSame(@NonNull News a, @NonNull News b) {
                    return Objects.equals(a.title, b.title)
                            && Objects.equals(a.description, b.description)
                            && Objects.equals(a.imageUrl, b.imageUrl)
                            && Objects.equals(a.publishedAt, b.publishedAt);
                }
            });
        }

        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_news, parent, false);
            return new VH(v);
        }

        @Override public void onBindViewHolder(@NonNull VH h, int position) {
            h.bind(getItem(position));
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView title, desc, date;
            ImageView image;
            MaterialCardView card;

            VH(@NonNull View v) {
                super(v);
                title = v.findViewById(R.id.title);
                desc = v.findViewById(R.id.desc);
                date = v.findViewById(R.id.date);
                image = v.findViewById(R.id.image);
                card = (MaterialCardView) v;
            }
            void bind(News n) {
                title.setText(n.title);
                desc.setText(n.description);
                // IMPORTANT : on utilise publishedAt (pas dateIso)
                date.setText(n.publishedAt);
                Glide.with(image.getContext()).load(n.imageUrl).into(image);
            }
        }
    }
}
