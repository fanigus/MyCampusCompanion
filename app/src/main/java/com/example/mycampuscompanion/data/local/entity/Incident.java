package com.example.mycampuscompanion.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "incidents")
public class Incident {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String title;
    public String description;
    public String mediaPath; // local file path for photo/video
    public double lat;
    public double lng;
    public long createdAt;

    public Incident(String title, String description, String mediaPath, double lat, double lng, long createdAt) {
        this.title = title;
        this.description = description;
        this.mediaPath = mediaPath;
        this.lat = lat;
        this.lng = lng;
        this.createdAt = createdAt;
    }
}
