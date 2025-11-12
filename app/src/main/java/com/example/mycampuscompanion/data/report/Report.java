package com.example.mycampuscompanion.data.report;

import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "reports")
public class Report {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String category;
    public String title;
    public String description;

    public long createdAt; // epoch millis

    @Nullable public Double lat;
    @Nullable public Double lng;

    @Nullable public String mediaUri; // image OR video
    public boolean isVideo;

    public boolean anonymous;

    public Report(String category, String title, String description, long createdAt,
                  @Nullable Double lat, @Nullable Double lng,
                  @Nullable String mediaUri, boolean isVideo, boolean anonymous) {
        this.category = category;
        this.title = title;
        this.description = description;
        this.createdAt = createdAt;
        this.lat = lat;
        this.lng = lng;
        this.mediaUri = mediaUri;
        this.isVideo = isVideo;
        this.anonymous = anonymous;
    }
}
