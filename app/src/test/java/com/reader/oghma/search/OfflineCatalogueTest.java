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

    @Test
    public void supportsSpellingAliasAndLabelsTheGermanOriginal() {
        assertEquals("The Picture of Dorian Gray",
                OfflineCatalogue.find("The Picture of Dorian Grey").get(0).title);
        UnifiedBookItem kafka = OfflineCatalogue.find("The Metamorphosis").get(0);
        assertEquals("de", kafka.language);
        assertEquals("de", HttpUrl.get(OfflineCatalogue.find("The Metamorphosis").get(1).downloadUrl).queryParameter("lang"));
    }

    @Test
    public void independentlyDiscoveredEditionsAreAlternativesOnlyForTheSameBookAndFormat() {
        UnifiedBookItem book = new UnifiedBookItem();
        book.source = UnifiedBookItem.Source.GUTENBERG;
        book.title = "A previously unknown book";
        book.author = "Example Author";
        book.language = "en";
        book.downloadUrl = "https://www.gutenberg.org/ebooks/123.epub3.images";

        UnifiedBookItem archive = new UnifiedBookItem();
        archive.source = UnifiedBookItem.Source.INTERNET_ARCHIVE;
        archive.isDownloadable = true;
        archive.title = book.title;
        archive.author = book.author;
        archive.language = "eng";
        archive.downloadUrl = "https://archive.org/download/example/book.epub";

        assertEquals(List.of(book, archive), OfflineCatalogue.downloadSources(book, List.of(archive)));
        archive.language = "de";
        assertEquals(List.of(book), OfflineCatalogue.downloadSources(book, List.of(archive)));
        archive.language = "en";
        archive.downloadFormat = "pdf";
        assertEquals(List.of(book), OfflineCatalogue.downloadSources(book, List.of(archive)));
    }

    @Test
    public void reportedTitlesCanBeFoundDuringAnOutage() {
        for (String query : List.of("Moby-Dick", "Dracula", "Romeo and Juliet", "The War of the Worlds",
                "Dorian Grey", "The Metamorphosis")) {
            UnifiedBookItem result = OfflineCatalogue.find(query).get(0);
            assertTrue(result.assetPath.startsWith("offline/"));
        }
    }

    @Test
    public void triesDistinctFileFromTheSameProviderAfterOtherProviders() {
        UnifiedBookItem first = new UnifiedBookItem();
        first.source = UnifiedBookItem.Source.INTERNET_ARCHIVE;
        first.title = "Test Book";
        first.author = "Test Author";
        first.downloadUrl = "https://archive.org/download/first/book.epub";

        UnifiedBookItem alternate = new UnifiedBookItem();
        alternate.source = first.source;
        alternate.title = first.title;
        alternate.author = first.author;
        alternate.isDownloadable = true;
        alternate.downloadUrl = "https://archive.org/download/second/book.epub";
        assertEquals(List.of(first, alternate),
                OfflineCatalogue.downloadSources(first, List.of(first, alternate, alternate)));
    }
}
