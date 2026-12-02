package com.reader.oghma.api;

import com.reader.oghma.search.OfflineCatalogue;

import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public final class CatalogueStatus {
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .callTimeout(12, TimeUnit.SECONDS)
            .build();

    public enum Endpoint {
        GUTENDEX("Gutendex search",
                "https://gutendex.com/books/?search=Alice&copyright=false&mime_type=application%2Fepub&page=1", false),
        GUTENBERG_CATALOGUE("Project Gutenberg catalog",
                "https://www.gutenberg.org/ebooks/search.opds/?query=Alice", false),
        GUTENBERG_EPUB("Project Gutenberg EPUBs",
                "https://www.gutenberg.org/ebooks/11.epub3.images", true),
        WIKISOURCE("Wikisource EPUBs", WikimediaClient.exportUrl(OfflineCatalogue.WIKISOURCE_TITLE), true),
        COMMONS_PDF("Wikimedia Commons PDFs", OfflineCatalogue.JEKYLL_PDF, false),
        ARCHIVE_SEARCH("Internet Archive search", InternetArchiveCatalogue.searchUrl("Dracula").toString(), false),
        ARCHIVE_PDF("Internet Archive PDFs", OfflineCatalogue.ARCHIVE_PDF, false);

        public final String label;
        public final String url;
        final boolean epub;

        Endpoint(String label, String url, boolean epub) {
            this.label = label;
            this.url = url;
            this.epub = epub;
        }
    }

    public enum State {
        CHECKING("Checking…"), AVAILABLE("Responding"), MAINTENANCE("Under maintenance"),
        UNAVAILABLE("Unavailable"), UNREACHABLE("Could not reach");

        public final String label;

        State(String label) {
            this.label = label;
        }
    }

    public interface Listener {
        void onResult(State state);
    }

    private CatalogueStatus() {
    }

    private static Request.Builder request(String url) {
        return new Request.Builder().url(url)
                .header("User-Agent", "Oghma/1.0 (+https://github.com/laksh-jain3103/Oghma)");
    }

    public static Call check(Endpoint endpoint, Listener listener) {
        Request.Builder request = request(endpoint.url);
        if (endpoint.epub || isPdf(endpoint)) {
            request.header("Range", "bytes=0-4095");
        }
        Call call = CLIENT.newCall(request.build());
        call.enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException exception) {
                if (!call.isCanceled()) {
                    listener.onResult(State.UNREACHABLE);
                }
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (Response ignored = response) {
                    listener.onResult(classify(endpoint, response.isSuccessful(),
                            response.peekBody(4096).bytes()));
                } catch (IOException exception) {
                    listener.onResult(State.UNREACHABLE);
                }
            }
        });
        return call;
    }

    static State classify(Endpoint endpoint, boolean success, byte[] prefix) {
        String text = new String(prefix, java.nio.charset.StandardCharsets.UTF_8)
                .trim().toLowerCase(Locale.ROOT);
        if (success && matchesEndpoint(endpoint, prefix, text)) {
            return State.AVAILABLE;
        }
        if (text.contains("temporarily down for maintenance")
                || (!success && text.contains("under maintenance"))) {
            return State.MAINTENANCE;
        }
        return State.UNAVAILABLE;
    }

    private static boolean isPdf(Endpoint endpoint) {
        return endpoint == Endpoint.COMMONS_PDF || endpoint == Endpoint.ARCHIVE_PDF;
    }

    private static boolean matchesEndpoint(Endpoint endpoint, byte[] prefix, String text) {
        if (isPdf(endpoint)) {
            return text.startsWith("%pdf-");
        }
        if (endpoint.epub) {
            return prefix.length >= 4 && prefix[0] == 'P' && prefix[1] == 'K'
                    && prefix[2] == 3 && prefix[3] == 4;
        }
        if (endpoint == Endpoint.ARCHIVE_SEARCH) {
            return text.startsWith("{") && text.contains("\"response\"") && text.contains("\"docs\"");
        }
        if (endpoint == Endpoint.GUTENDEX) {
            return text.startsWith("{") && text.contains("\"results\"");
        }
        return text.contains("<feed") && text.contains("opds");
    }
}
