package com.reader.oghma.search;

import com.reader.oghma.api.WikimediaClient;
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

    private static final String[][] OFFLINE_EDITIONS = {
            {"moby-dick", "Moby-Dick", "Herman Melville"},
            {"dracula", "Dracula", "Bram Stoker"},
            {"romeo-and-juliet", "Romeo and Juliet", "William Shakespeare"},
            {"war-of-the-worlds", "The War of the Worlds", "H. G. Wells"},
            {"dorian-gray", "The Picture of Dorian Gray", "Oscar Wilde"},
            {"time-machine", "The Time Machine", "H. G. Wells"},
            {"little-women", "Little Women", "Louisa May Alcott"},
            {"secret-garden", "The Secret Garden", "Frances Hodgson Burnett"},
            {"metamorphosis-de", "The Metamorphosis / Die Verwandlung (German original)", "Franz Kafka", "de"}
    };

    private static final String[][] WIKISOURCE_BOOKS = {
            {WIKISOURCE_TITLE, WIKISOURCE_TITLE, "Robert Louis Stevenson"},
            {"The Wonderful Wizard of Oz", "The Wonderful Wizard of Oz", "L. Frank Baum"},
            {"A Little Princess", "A Little Princess", "Frances Hodgson Burnett"},
            {"The Yellow Wallpaper", "The Yellow Wallpaper", "Charlotte Perkins Gilman"},
            {"The Secret Garden", "The Secret Garden", "Frances Hodgson Burnett"},
            {"The Picture of Dorian Gray (1891)", "The Picture of Dorian Gray", "Oscar Wilde"},
            {"The Gift of the Magi", "The Gift of the Magi", "O. Henry"},
            {"The Tell-Tale Heart", "The Tell-Tale Heart", "Edgar Allan Poe"},
            {"Dracula", "Dracula", "Bram Stoker"},
            {"Moby-Dick (1851) US edition", "Moby-Dick", "Herman Melville"},
            {"The War of the Worlds (1898)", "The War of the Worlds", "H. G. Wells"},
            {"The Time Machine (Heinemann text)", "The Time Machine", "H. G. Wells"},
            {"Little Women", "Little Women", "Louisa May Alcott"},
            {"Die Verwandlung (Franz Kafka)", "The Metamorphosis / Die Verwandlung (German original)", "Franz Kafka", "de"}
    };

    private static final String COMMONS = "https://upload.wikimedia.org/wikipedia/commons/";
    public static final String JEKYLL_PDF = COMMONS
            + "1/1c/Strange_case_of_Dr._Jekyll_and_Mr._Hyde_%28IA_strangecaseofdrj00stevrich%29.pdf";

    public static final String ARCHIVE_PDF = archivePdf("cu31924105428902");

    private static final String[][] COMMONS_PDFS = {
            {COMMONS + "4/47/Alice%27s_adventures_in_Wonderland_%28IA_adventuresalices00carrrich%29.pdf",
                    "Alice's Adventures in Wonderland", "Lewis Carroll", "adventuresalices00carrrich"},
            {COMMONS + "6/6e/Frankenstein%3B_or%2C_The_modern_Prometheus_%28IA_cu31924105428902%29.pdf",
                    "Frankenstein", "Mary Shelley", "cu31924105428902"},
            {JEKYLL_PDF, WIKISOURCE_TITLE, "Robert Louis Stevenson", "strangecaseofdrj00stevrich"},
            {COMMONS + "5/51/The_Wonderful_Wizard_of_Oz.pdf", "The Wonderful Wizard of Oz", "L. Frank Baum"}
    };

    private OfflineCatalogue() {
    }

    public static List<UnifiedBookItem> find(String query) {
        String normalized = normalize(searchQuery(query));
        List<UnifiedBookItem> books = new ArrayList<>();
        addMatches(books, STARTER_BOOKS, UnifiedBookItem.Source.BUNDLED, normalized);
        if (!normalized.isEmpty()) {
            addMatches(books, OFFLINE_EDITIONS, UnifiedBookItem.Source.BUNDLED, normalized);
            addMatches(books, WIKISOURCE_BOOKS, UnifiedBookItem.Source.WIKISOURCE, normalized);
            addMatches(books, COMMONS_PDFS, UnifiedBookItem.Source.WIKIMEDIA_COMMONS, normalized);
        }
        return books;
    }

    public static List<UnifiedBookItem> downloadSources(UnifiedBookItem selected) {
        return downloadSources(selected, java.util.Collections.emptyList());
    }

    public static List<UnifiedBookItem> downloadSources(UnifiedBookItem selected,
                                                         List<UnifiedBookItem> onlineEditions) {
        List<UnifiedBookItem> sources = new ArrayList<>();
        sources.add(selected);
        if (selected.source == UnifiedBookItem.Source.WIKIMEDIA_COMMONS) {
            for (String[] scan : COMMONS_PDFS) {
                if (scan.length == 4 && scan[0].equals(selected.downloadUrl)) {
                    UnifiedBookItem mirror = new UnifiedBookItem();
                    mirror.source = UnifiedBookItem.Source.INTERNET_ARCHIVE;
                    mirror.title = selected.title;
                    mirror.author = selected.author;
                    mirror.language = selected.language;
                    mirror.downloadFormat = "pdf";
                    mirror.downloadUrl = archivePdf(scan[3]);
                    mirror.mirroredCatalogueKey = selected.catalogueKey();
                    sources.add(mirror);
                    break;
                }
            }
        }

        if (selected.title == null || selected.author == null
                || normalizedIdentity(selected.author).isEmpty()
                || "unknownauthor".equals(normalizedIdentity(selected.author))) {
            return sources;
        }

        String title = selected.title;
        String author = selected.author;
        if (selected.source == UnifiedBookItem.Source.GUTENBERG && selected.gutenbergId == 84) {
            title = "Frankenstein";
            author = "Mary Shelley";
        } else if (selected.source == UnifiedBookItem.Source.GUTENBERG
                && (selected.gutenbergId == 2701 || selected.gutenbergId == 15 || selected.gutenbergId == 2489)) {
            title = "Moby-Dick";
            author = "Herman Melville";
        }
        String titleKey = normalizedIdentity(title);
        String authorKey = normalizedIdentity(author);
        List<UnifiedBookItem> alternatives = find(title);
        alternatives.addAll(onlineEditions);
        java.util.Set<UnifiedBookItem.Source> seen = java.util.EnumSet.noneOf(UnifiedBookItem.Source.class);
        for (UnifiedBookItem source : sources) seen.add(source.source);
        List<UnifiedBookItem> sameProvider = new ArrayList<>();
        java.util.Set<String> usedLocations = new java.util.HashSet<>();
        for (UnifiedBookItem source : sources) usedLocations.add(source.assetPath == null ? source.downloadUrl : source.assetPath);
        for (UnifiedBookItem candidate : alternatives) {
            if (candidate.isDownloadable && candidate.title != null && candidate.author != null
                    && selected.downloadFormat.equals(candidate.downloadFormat)
                    && compatibleLanguages(selected.language, candidate.language)
                    && titleKey.equals(normalizedIdentity(candidate.title))
                    && authorKey.equals(normalizedIdentity(candidate.author))
                    && usedLocations.add(candidate.assetPath == null ? candidate.downloadUrl : candidate.assetPath)) {
                if (seen.add(candidate.source)) {
                    sources.add(candidate);
                } else if (candidate.downloadUrl != null && sameProvider.size() < 2) {
                    sameProvider.add(candidate);
                }
            }
        }
        sources.addAll(sameProvider);
        return sources;
    }

    private static boolean compatibleLanguages(String left, String right) {
        return left == null || left.trim().isEmpty() || right == null || right.trim().isEmpty()
                || languageKey(left).equals(languageKey(right));
    }

    private static String languageKey(String language) {
        java.util.Locale locale = java.util.Locale.forLanguageTag(language.trim());
        try {
            return locale.getISO3Language();
        } catch (java.util.MissingResourceException exception) {
            return locale.getLanguage();
        }
    }

    private static String archivePdf(String identifier) {
        return "https://archive.org/download/" + identifier + "/" + identifier + ".pdf";
    }

    private static String normalizedIdentity(String value) {
        return value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private static void addMatches(List<UnifiedBookItem> results, String[][] catalogue,
                                   UnifiedBookItem.Source source, String query) {
        boolean pdf = source == UnifiedBookItem.Source.WIKIMEDIA_COMMONS;
        String format = pdf ? "pdf" : "epub";
        for (String[] edition : catalogue) {
            if (!BookSearchMatcher.matches(normalize(edition[1]), normalize(edition[2]),
                    format, null, query)) {
                continue;
            }
            UnifiedBookItem book = new UnifiedBookItem();
            book.source = source;
            book.title = edition[1];
            book.author = edition[2];
            book.isDownloadable = true;
            book.downloadFormat = format;
            book.language = !pdf && edition.length == 4 ? edition[3] : "en";
            if (source == UnifiedBookItem.Source.BUNDLED) {
                boolean starter = catalogue == STARTER_BOOKS;
                book.assetPath = (starter ? "starter/" : "offline/") + edition[0] + ".epub";
                if (starter) book.coverUrl = "file:///android_asset/starter/" + edition[0] + ".jpg";
            } else {
                book.downloadUrl = pdf ? edition[0] : WikimediaClient.exportUrl(book.language, edition[0]);
            }
            results.add(book);
        }
    }

    public static String searchQuery(String query) {
        return query.replaceAll("(?i)(\\bdorian\\s+)grey\\b", "$1Gray");
    }

    private static String normalize(String value) {
        return value.replaceAll("(?i)['’]s\\b", "")
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }
}
