package com.reader.oghma.search;

import com.reader.oghma.api.model.GoogleBookItem;

import java.util.List;

public class UnifiedBookItem {
    public enum Source {
        GUTENBERG("Project Gutenberg"),
        WIKISOURCE("Wikisource"),
        WIKIMEDIA_COMMONS("Wikimedia Commons"),
        INTERNET_ARCHIVE("Internet Archive"),
        BUNDLED("Included with Oghma"),
        GOOGLE_BOOKS("Google Books");

        public final String label;

        Source(String label) {
            this.label = label;
        }
    }

    public Source source;
    public String title;
    public String author;
    public String publishedDate;
    public String language;
    public String coverUrl;
    public boolean isDownloadable;
    public String downloadUrl;
    public String downloadFormat = "epub";
    public String assetPath;

    String mirroredCatalogueKey;

    public String catalogueKey() {
        if (mirroredCatalogueKey != null) return mirroredCatalogueKey;
        switch (source) {
            case GUTENBERG:
                return "gutenberg:" + gutenbergId;
            case WIKISOURCE:
                return "wikisource:" + downloadUrl;
            case INTERNET_ARCHIVE:
                return "internet-archive:" + downloadUrl;
            case WIKIMEDIA_COMMONS:
                return "wikimedia-commons:" + downloadUrl;
            case BUNDLED:
                return "bundled:" + assetPath;
            default:
                return null;
        }
    }
    public String previewUrl;
    public GoogleBookItem googleBookItem;
    public int gutenbergId;
    public List<String> categories;
}
