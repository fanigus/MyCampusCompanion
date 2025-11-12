package com.example.mycampuscompanion.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import com.example.mycampuscompanion.data.local.entity.Incident;

@Dao
public interface IncidentDao {
    @Insert
    void insert(Incident incident);

    @Query("SELECT * FROM incidents ORDER BY createdAt DESC")
    LiveData<List<Incident>> loadAll();
}
