package com.example.mycampuscompanion.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.mycampuscompanion.data.local.entity.News;

import java.util.List;

@Dao
public interface NewsDao {
    @Query("SELECT * FROM news ORDER BY id DESC")
    LiveData<List<News>> loadAll();   // ⬅️ LiveData car ton repo retourne LiveData

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<News> list);

    @Query("DELETE FROM news")
    void clear();
}
