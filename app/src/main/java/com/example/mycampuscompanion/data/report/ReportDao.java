package com.example.mycampuscompanion.data.report;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ReportDao {
    @Insert
    long insert(Report r);

    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    List<Report> listAll();

    @Query("SELECT * FROM reports WHERE id = :id LIMIT 1")
    Report getById(long id);

    @Query("DELETE FROM reports")
    void clear();
}
