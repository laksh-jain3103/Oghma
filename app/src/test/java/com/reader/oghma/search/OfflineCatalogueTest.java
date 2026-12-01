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
}
