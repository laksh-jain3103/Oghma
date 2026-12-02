package com.reader.oghma.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.reader.oghma.search.UnifiedBookItem;
import com.reader.oghma.util.AuthorUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Url;

public final class InternetArchiveCatalogue {
    private static final HttpUrl BASE = HttpUrl.get("https://archive.org/");
    private static final String PUBLIC_DOMAIN = "https://creativecommons.org/publicdomain/";
    private static final String[] MARKS = {"mark/1.0/", "zero/1.0/"};
    private static final int MAX_DETAILS = 16;

    private static final Api API = new Retrofit.Builder()
            .baseUrl(BASE)
            .client(new OkHttpClient.Builder()
                    .callTimeout(12, TimeUnit.SECONDS)
                    .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                            .header("User-Agent", "Oghma/1.0 (+https://github.com/laksh-jain3103/Oghma)")
                            .build()))
                    .build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(Api.class);

    interface Api {
        @GET
        Call<JsonObject> search(@Url HttpUrl url);

        @GET("metadata/{identifier}")
        Call<JsonObject> metadata(@Path("identifier") String identifier);
    }

    private InternetArchiveCatalogue() {}

    public static Call<JsonObject> search(String query) {
        return API.search(searchUrl(query));
    }

    public static HttpUrl searchUrl(String query) {
        boolean subject = query.toLowerCase(Locale.ROOT).startsWith("subject:");
        String term = (subject ? query.substring(8) : query)
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        if (term.isEmpty()) term = query.replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        String phrase = "\"" + term + "\"";
        String match = subject ? "subject:" + phrase : "(title:" + phrase + " OR creator:" + phrase + ")";
        StringBuilder rights = new StringBuilder("(rights:\"Public Domain\" OR collection:gutenberg");
        for (String mark : MARKS) {
            rights.append(" OR licenseurl:\"").append(PUBLIC_DOMAIN).append(mark).append("\"");
            rights.append(" OR licenseurl:\"http").append(PUBLIC_DOMAIN.substring(5)).append(mark).append("\"");
        }
        rights.append(')');
        return BASE.newBuilder().addPathSegment("advancedsearch.php")
                .addQueryParameter("q", "mediatype:texts AND " + match + " AND " + rights
                        + " AND (format:EPUB OR format:\"Text PDF\" OR format:\"Image Container PDF\")")
                .addQueryParameter("fl[]", "identifier")
                .addQueryParameter("fl[]", "title")
                .addQueryParameter("rows", "50")
                .addQueryParameter("output", "json")
                .build();
    }

    public static Call<JsonObject> metadata(String identifier) {
        return API.metadata(identifier);
    }

    public static List<String> identifiers(JsonObject search, String query) {
        List<JsonObject> entries = new ArrayList<>();
        for (JsonElement row : array(object(search, "response"), "docs")) {
            if (row.isJsonObject() && text(row.getAsJsonObject(), "identifier").matches("[A-Za-z0-9][A-Za-z0-9_.-]*")) {
                entries.add(row.getAsJsonObject());
            }
        }
        String key = identity(query);
        entries.sort(Comparator.comparingInt(row -> {
            String title = identity(text(row, "title"));
            if (title.equals(key)) return 0;
            return title.startsWith(key) ? 1 : 2;
        }));
        List<String> identifiers = new ArrayList<>();
        for (JsonObject row : entries) {
            String id = text(row, "identifier");
            if (!identifiers.contains(id)) identifiers.add(id);
            if (identifiers.size() == MAX_DETAILS) break;
        }
        return identifiers;
    }

    public static List<UnifiedBookItem> downloadableEditions(JsonObject response, String identifier) {
        List<UnifiedBookItem> editions = new ArrayList<>();
        JsonObject item = object(response, "metadata");
        String title = text(item, "title").trim();
        if (title.isEmpty() || !"texts".equals(text(item, "mediatype")) || restricted(item, "access-restricted-item")
                || restricted(response, "is_dark") || !explicitlyPublicDomain(item)) {
            return editions;
        }

        JsonObject epub = null;
        JsonObject pdf = null;
        for (JsonElement element : array(response, "files")) {
            if (!element.isJsonObject()) continue;
            JsonObject file = element.getAsJsonObject();
            String name = text(file, "name");
            if (name.isEmpty() || restricted(file, "private") || name.contains("/") || name.contains("\\") || name.endsWith("_lcp.epub")) continue;
            String lower = name.toLowerCase(Locale.ROOT);
            if (lower.endsWith(".epub") && preferred(file, epub)) epub = file;
            if (lower.endsWith(".pdf") && preferred(file, pdf)) pdf = file;
        }

        if (epub != null) editions.add(edition(item, identifier, title, epub, "epub"));
        if (pdf != null) editions.add(edition(item, identifier, title, pdf, "pdf"));
        return editions;
    }

    private static boolean explicitlyPublicDomain(JsonObject item) {
        String license = text(item, "licenseurl").trim().replaceFirst("^http:", "https:");
        String rights = text(item, "rights").trim();
        if ("Public domain in the USA.".equalsIgnoreCase(rights)) {
            for (JsonElement collection : array(item, "collection")) {
                if (collection.isJsonPrimitive() && "gutenberg".equals(collection.getAsString())) return true;
            }
            if ("gutenberg".equals(text(item, "collection"))) return true;
        }

        // User-supplied rights labels can misidentify recent translations as public domain.
        boolean marked = false;
        for (String mark : MARKS) {
            if (license.equals(PUBLIC_DOMAIN + mark)
                    || license.equals(PUBLIC_DOMAIN + mark.substring(0, mark.length() - 1))) {
                marked = true;
                break;
            }
        }
        String date = text(item, "date").trim();
        if (!date.matches("[0-9]{4}($|[-/].*)")) return false;
        int year = Integer.parseInt(date.substring(0, 4));
        int cutoff = java.time.Year.now(java.time.Clock.systemUTC()).getValue() - 96;
        return year > 0 && year <= cutoff && (marked || "public domain".equalsIgnoreCase(rights));
    }

    private static boolean preferred(JsonObject candidate, JsonObject current) {
        return current == null || ("original".equals(text(candidate, "source"))
                && !"original".equals(text(current, "source")));
    }

    private static UnifiedBookItem edition(JsonObject data, String identifier, String title,
                                           JsonObject file, String format) {
        UnifiedBookItem item = new UnifiedBookItem();
        item.source = UnifiedBookItem.Source.INTERNET_ARCHIVE;
        item.author = AuthorUtils.cleanAuthor(AuthorUtils.fromLastFirst(text(data, "creator")
                .replaceFirst("\\s*\\([^)]*\\)(?=,?\\s+\\d{4}[-–]\\d{0,4}$)", "")
                .replaceFirst(",?\\s+\\d{4}[-–]\\d{0,4}$", "")));
        item.title = title.replaceFirst("(?i)\\s+by\\s+" + java.util.regex.Pattern.quote(item.author)
                + "\\s+pg\\s*\\d+$", "");
        item.publishedDate = text(data, "date");
        item.language = text(data, "language");
        item.coverUrl = BASE.newBuilder().addPathSegments("services/img").addPathSegment(identifier).build().toString();
        item.isDownloadable = true;
        item.downloadFormat = format;
        item.downloadUrl = fileUrl(identifier, text(file, "name"));
        return item;
    }

    public static String fileUrl(String identifier, String file) {
        return BASE.newBuilder().addPathSegment("download").addPathSegment(identifier)
                .addPathSegment(file).build().toString();
    }

    private static boolean restricted(JsonObject object, String key) {
        String value = text(object, key);
        return !value.isEmpty() && !("false".equalsIgnoreCase(value) || "0".equals(value));
    }

    private static String text(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value != null && value.isJsonArray() && !value.getAsJsonArray().isEmpty()) {
            value = value.getAsJsonArray().get(0);
        }
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    private static JsonObject object(JsonObject parent, String key) {
        JsonElement item = parent.get(key);
        return item != null && item.isJsonObject() ? item.getAsJsonObject() : new JsonObject();
    }

    private static JsonArray array(JsonObject parent, String key) {
        JsonElement item = parent.get(key);
        return item != null && item.isJsonArray() ? item.getAsJsonArray() : new JsonArray();
    }

    private static String identity(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }
}
