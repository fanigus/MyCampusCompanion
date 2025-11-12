package com.example.mycampuscompanion.ui.news;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mycampuscompanion.data.NewsRepository;
import com.example.mycampuscompanion.data.local.entity.News;

import java.util.List;

public class NewsViewModel extends AndroidViewModel {
    private final NewsRepository repo;
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);

    public NewsViewModel(@NonNull Application app) {
        super(app);
        repo = new NewsRepository(app);
    }

    public LiveData<List<News>> news() { return repo.observeNews(); }
    public LiveData<Boolean> loading() { return loading; }
    public LiveData<String> error() { return error; }

    public void refresh() {
        loading.postValue(true);
        error.postValue(null);
        repo.refreshAsync((ok, err) -> {
            loading.postValue(false);
            if (!ok) error.postValue(err != null ? err : "Erreur de chargement");
        });
    }
}
