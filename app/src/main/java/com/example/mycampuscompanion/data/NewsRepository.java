package com.example.mycampuscompanion.data;

import android.content.Context;

import androidx.room.Room;

import com.example.mycampuscompanion.BuildConfig;
import com.example.mycampuscompanion.data.local.entity.News;
import com.example.mycampuscompanion.data.remote.NewsApi;
import com.example.mycampuscompanion.data.remote.NewsDto;
import com.example.mycampuscompanion.data.local.AppDatabase;
import com.example.mycampuscompanion.data.local.dao.NewsDao;

import com.google.gson.Gson;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class NewsRepository {

    public interface OnRefreshListener {
        void onDone(boolean ok, String error);
    }

    private final AppDatabase db;
    private final NewsApi api;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);

    public NewsRepository(Context ctx) {
        db = Room.databaseBuilder(ctx.getApplicationContext(), AppDatabase.class, "mycampus.db")
                .fallbackToDestructiveMigration()
                .build();

        iso.setTimeZone(TimeZone.getTimeZone("GMT"));

        OkHttpClient.Builder client = new OkHttpClient.Builder();
        if (BuildConfig.LOG_NETWORK) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);
            client.addInterceptor(logging);
        }

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://jsonplaceholder.typicode.com/")
                .client(client.build())
                .addConverterFactory(GsonConverterFactory.create(new Gson()))
                .build();

        api = retrofit.create(NewsApi.class);
    }

    public androidx.lifecycle.LiveData<List<News>> observeNews() {
        return db.newsDao().loadAll();
    }

    public void refreshAsync(OnRefreshListener cb) {
        io.execute(() -> {
            try {
                List<NewsDto> dtos = api.getNews().execute().body();
                if (dtos == null) dtos = new ArrayList<>();
                List<News> mapped = new ArrayList<>();
                long now = System.currentTimeMillis();
                for (NewsDto d : dtos) {
                    String date = iso.format(new Date(now - (long) d.id * 3600_000L));
                    String img = "https://picsum.photos/seed/" + d.id+1 + "/800/500";
                    mapped.add(new News(d.title, d.body, img, date));
                }
                List<News> finalMapped = mapped;
                db.runInTransaction(() -> {
                    db.newsDao().clear();
                    db.newsDao().insertAll(finalMapped);
                });
                if (cb != null) cb.onDone(true, null);
            } catch (Exception e) {
                if (cb != null) cb.onDone(false, e.getMessage());
            }
        });
    }
}
