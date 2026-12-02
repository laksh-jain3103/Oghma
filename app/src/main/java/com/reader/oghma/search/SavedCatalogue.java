package com.reader.oghma.search;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Recent results retain discovery metadata across catalog outages and app restarts. */
public final class SavedCatalogue {
    private static final Gson GSON = new Gson();
    private static final long MAX_AGE = TimeUnit.DAYS.toMillis(7);
    private static final int MAX_QUERIES = 16;
    private static final int MAX_RESULTS = 32;
    private final SharedPreferences preferences;

    public SavedCatalogue(Context context) {
        preferences = context.getSharedPreferences("recent_archive_results", Context.MODE_PRIVATE);
    }

    public List<UnifiedBookItem> find(String query) {
        Entry entry = read(preferences.getString(key(query), null));
        return entry == null ? Collections.emptyList() : entry.books;
    }

    public void save(String query, List<UnifiedBookItem> books) {
        if (books.isEmpty()) return;
        String key = key(query);
        Entry entry = new Entry();
        entry.savedAt = System.currentTimeMillis();
        entry.books = new ArrayList<>(books.subList(0, Math.min(MAX_RESULTS, books.size())));

        SharedPreferences.Editor update = preferences.edit().putString(key, GSON.toJson(entry));
        List<String> retained = new ArrayList<>();
        for (String existing : preferences.getAll().keySet()) {
            if (existing.equals(key)) continue;
            if (read(preferences.getString(existing, null)) == null) {
                update.remove(existing);
            } else {
                retained.add(existing);
            }
        }
        retained.sort(Comparator.comparingLong(existing -> {
            Entry saved = read(preferences.getString(existing, null));
            return saved == null ? Long.MIN_VALUE : saved.savedAt;
        }));
        for (int i = 0; i < retained.size() - (MAX_QUERIES - 1); i++) update.remove(retained.get(i));
        update.apply();
    }

    private static String key(String query) {
        return query.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static Entry read(String value) {
        try {
            Entry entry = GSON.fromJson(value, Entry.class);
            long age = entry == null ? -1 : System.currentTimeMillis() - entry.savedAt;
            return age >= 0 && age <= MAX_AGE && entry.books != null ? entry : null;
        } catch (JsonParseException exception) {
            return null;
        }
    }

    private static final class Entry {
        long savedAt;
        List<UnifiedBookItem> books;
    }
}
