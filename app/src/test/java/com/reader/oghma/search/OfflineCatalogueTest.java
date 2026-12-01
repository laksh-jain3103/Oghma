package com.reader.oghma.search;

import org.junit.Test;

import java.util.List;

import okhttp3.HttpUrl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class OfflineCatalogueTest {
    @Test
    public void starterShelfIncludesFiveDistinctBundledBooks() {
        List<UnifiedBookItem> books = OfflineCatalogue.find("");
        assertEquals(5, books.size());
        assertEquals(5, books.stream().map(UnifiedBookItem::catalogueKey).distinct().count());
        assertTrue(books.stream().allMatch(book -> book.source == UnifiedBookItem.Source.BUNDLED
                && book.assetPath.endsWith(".epub") && book.isDownloadable));
    }

    @Test
    public void searchMatchesBundledTitlesAndFindsIndependentWikisourceEditions() {
        assertEquals("starter/alice.epub", OfflineCatalogue.find("Alice’s in Wonderland").get(0).assetPath);
        UnifiedBookItem wizard = OfflineCatalogue.find("wizard of oz").get(0);
        assertEquals(UnifiedBookItem.Source.WIKISOURCE, wizard.source);
        HttpUrl url = HttpUrl.get(wizard.downloadUrl);
        assertNotNull(url);
        assertEquals("ws-export.wmcloud.org", url.host());
        assertEquals("The Wonderful Wizard of Oz", url.queryParameter("page"));
        assertEquals("epub-3", url.queryParameter("format"));
    }
    @Test
    public void findsPublicDomainPdfAlongsideTheBundledEpub() {
        List<UnifiedBookItem> books = OfflineCatalogue.find("frankenstein");
        assertEquals(UnifiedBookItem.Source.BUNDLED, books.get(0).source);
        assertEquals("epub", books.get(0).downloadFormat);
        UnifiedBookItem scan = books.get(1);
        assertEquals(UnifiedBookItem.Source.WIKIMEDIA_COMMONS, scan.source);
        assertEquals("pdf", scan.downloadFormat);
        assertEquals("upload.wikimedia.org", HttpUrl.get(scan.downloadUrl).host());
    }
    @Test
    public void fallbackPreservesFormatAndMatchesTheWork() {
        List<UnifiedBookItem> editions = OfflineCatalogue.find("frankenstein");
        UnifiedBookItem scan = editions.get(1);
        List<UnifiedBookItem> pdfSources = OfflineCatalogue.downloadSources(scan);
        assertEquals(2, pdfSources.size());
        assertEquals(UnifiedBookItem.Source.INTERNET_ARCHIVE, pdfSources.get(1).source);
        assertEquals(scan.catalogueKey(), pdfSources.get(1).catalogueKey());
        assertEquals("pdf", pdfSources.get(1).downloadFormat);

        UnifiedBookItem gutenberg = new UnifiedBookItem();
        gutenberg.source = UnifiedBookItem.Source.GUTENBERG;
        gutenberg.title = "Frankenstein; Or, The Modern Prometheus";
        gutenberg.author = "Mary Wollstonecraft Shelley";
        gutenberg.gutenbergId = 84;
        List<UnifiedBookItem> epubSources = OfflineCatalogue.downloadSources(gutenberg);
        assertEquals(2, epubSources.size());
        assertEquals("starter/frankenstein.epub", epubSources.get(1).assetPath);
        assertEquals("epub", epubSources.get(1).downloadFormat);

        gutenberg.gutenbergId = 999999;
        gutenberg.title = "Frankenstein";
        gutenberg.author = "Another Author";
        assertEquals(1, OfflineCatalogue.downloadSources(gutenberg).size());
    }
}
