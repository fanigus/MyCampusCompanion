package com.example.mycampuscompanion.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "news")
public class News {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String title;
    public String description;
    public String imageUrl;
    public String publishedAt; // ISO string, tu lui passes déjà un String

    public News(String title, String description, String imageUrl, String publishedAt) {
        this.title = title;
        this.description = description;
        this.imageUrl = imageUrl;
        this.publishedAt = publishedAt;
    }
}
