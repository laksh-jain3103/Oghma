package com.reader.oghma.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(indices = @Index(value = "catalogueKey", unique = true))
public class Book {
    @PrimaryKey(autoGenerate = true)
    public int bookId;
    public String title;
    public String author;
    public String filePath;
    public String coverPath;
    public String format;
    public String catalogueSource;
    public String catalogueKey;
    public long addedAt;
    public boolean isBookmarked;

    @NonNull
    @ColumnInfo(defaultValue = "PENDING")
    public String tagStatus = "PENDING";

    @ColumnInfo(defaultValue = "0")
    public int tagAttempts = 0;
}