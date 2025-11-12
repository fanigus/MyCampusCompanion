package com.example.mycampuscompanion.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.mycampuscompanion.data.report.Report;
import com.example.mycampuscompanion.data.report.ReportDao;

import com.example.mycampuscompanion.data.local.entity.News;
import com.example.mycampuscompanion.data.local.dao.NewsDao;

@Database(
        entities = { Report.class, News.class },
        version = 2,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;

    public abstract ReportDao reportDao();
    public abstract NewsDao newsDao();

    public static AppDatabase get(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "mycampus.db"
                    ).fallbackToDestructiveMigration().build();
                }
            }
        }
        return INSTANCE;
    }
}
