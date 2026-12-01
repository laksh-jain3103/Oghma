package com.reader.oghma.search;

import com.reader.oghma.api.WikisourceClient;
import com.reader.oghma.util.BookSearchMatcher;

import java.util.ArrayList;
import java.util.List;

/** Bundled books and a curated selection of complete Wikisource editions. */
public final class OfflineCatalogue {
    public static final String WIKISOURCE_TITLE = "The Strange Case of Dr. Jekyll and Mr. Hyde";

    private static final String[][] STARTER_BOOKS = {
            {"alice", "Alice's Adventures in Wonderland", "Lewis Carroll"},
            {"frankenstein", "Frankenstein", "Mary Shelley"},
            {"pride-and-prejudice", "Pride and Prejudice", "Jane Austen"},
            {"jekyll-and-hyde", WIKISOURCE_TITLE, "Robert Louis Stevenson"},
            {"sherlock-holmes", "The Adventures of Sherlock Holmes", "Arthur Conan Doyle"}
    };

    private static final String[][] WIKISOURCE_BOOKS = {
            {WIKISOURCE_TITLE, WIKISOURCE_TITLE, "Robert Louis Stevenson"},
            {"The Wonderful Wizard of Oz", "The Wonderful Wizard of Oz", "L. Frank Baum"},
            {"A Little Princess", "A Little Princess", "Frances Hodgson Burnett"},
            {"The Yellow Wallpaper", "The Yellow Wallpaper", "Charlotte Perkins Gilman"},
            {"The Secret Garden", "The Secret Garden", "Frances Hodgson Burnett"},
            {"The Picture of Dorian Gray (1891)", "The Picture of Dorian Gray", "Oscar Wilde"},
            {"The Gift of the Magi", "The Gift of the Magi", "O. Henry"},
            {"The Tell-Tale Heart", "The Tell-Tale Heart", "Edgar Allan Poe"}
    };

    private OfflineCatalogue() {
    }

    public static List<UnifiedBookItem> find(String query) {
        String normalized = normalize(query);
        List<UnifiedBookItem> books = new ArrayList<>();
        addMatches(books, STARTER_BOOKS, UnifiedBookItem.Source.BUNDLED, normalized);
        if (!normalized.isEmpty()) {
            addMatches(books, WIKISOURCE_BOOKS, UnifiedBookItem.Source.WIKISOURCE, normalized);
        }
        return books;
    }

    private static void addMatches(List<UnifiedBookItem> results, String[][] catalogue,
                                   UnifiedBookItem.Source source, String query) {
        for (String[] edition : catalogue) {
            if (!BookSearchMatcher.matches(normalize(edition[1]), normalize(edition[2]),
                    "epub", null, query)) {
                continue;
            }
            UnifiedBookItem book = new UnifiedBookItem();
            book.source = source;
            book.title = edition[1];
            book.author = edition[2];
            book.isDownloadable = true;
            if (source == UnifiedBookItem.Source.BUNDLED) {
                book.assetPath = "starter/" + edition[0] + ".epub";
                book.coverUrl = "file:///android_asset/starter/" + edition[0] + ".jpg";
            } else {
                book.downloadUrl = WikisourceClient.exportUrl(edition[0]);
            }
            results.add(book);
        }
    }

    private static String normalize(String value) {
        return value.replaceAll("(?i)['’]s\\b", "")
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }
}
