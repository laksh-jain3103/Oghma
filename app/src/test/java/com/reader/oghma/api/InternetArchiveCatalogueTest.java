package com.reader.oghma.api;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.reader.oghma.search.UnifiedBookItem;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class InternetArchiveCatalogueTest {
    @Test
    public void searchesForTitleOrAuthorAndRanksExactTitleFirst() {
        String query = InternetArchiveCatalogue.searchUrl("Moby-Dick").queryParameter("q");
        assertTrue(query.contains("title:\"Moby Dick\""));
        assertTrue(query.contains("creator:\"Moby Dick\""));
        JsonObject search = json("{\"response\":{\"docs\":["
                + "{\"title\":\"Comments on Moby-Dick\",\"identifier\":\"commentary\"},"
                + "{\"title\":\"Moby Dick\",\"identifier\":\"novel\"},"
                + "{\"title\":\"Moby Dick\",\"identifier\":\"..\"}]}}");
        assertEquals(List.of("novel", "commentary"), InternetArchiveCatalogue.identifiers(search, "Moby-Dick"));
    }

    @Test
    public void onlyOffersPublicFilesOfTheSelectedFormats() {
        JsonObject metadata = item("\"licenseurl\":\"http://creativecommons.org/publicdomain/mark/1.0/\",\"date\":\"1897\"",
                "{\"name\":\"book.epub\"},{\"name\":\"book scan.pdf\"},"
                + "{\"name\":\"private.pdf\",\"private\":true,\"source\":\"original\"}");
        List<UnifiedBookItem> editions = InternetArchiveCatalogue.downloadableEditions(metadata, "example");
        assertEquals(2, editions.size());
        assertEquals("epub", editions.get(0).downloadFormat);
        assertEquals("pdf", editions.get(1).downloadFormat);
        assertEquals("https://archive.org/download/example/book%20scan.pdf", editions.get(1).downloadUrl);
        assertFalse(editions.get(0).catalogueKey().equals(editions.get(1).catalogueKey()));
    }

    @Test
    public void excludesRecentRightsClaimsAndRestrictedItems() {
        String file = "{\"name\":\"book.epub\"}";
        assertTrue(InternetArchiveCatalogue.downloadableEditions(
                item("\"rights\":\"Public Domain\",\"date\":\"2002\"", file), "modern-translation").isEmpty());
        assertTrue(InternetArchiveCatalogue.downloadableEditions(
                item("\"rights\":\"Public Domain\",\"date\":\"1897\",\"access-restricted-item\":\"true\"", file),
                "restricted").isEmpty());
        assertTrue(InternetArchiveCatalogue.downloadableEditions(
                item("\"licenseurl\":\"http://creativecommons.org/publicdomain/zero/1.0/\"", file),
                "undated-user-upload").isEmpty());
        assertEquals(1, InternetArchiveCatalogue.downloadableEditions(
                item("\"rights\":\"Public domain in the USA.\",\"collection\":[\"gutenberg\"]", file),
                "catalogue-mirror").size());
    }

    private static JsonObject item(String metadata, String files) {
        return json("{\"metadata\":{\"title\":\"Book\",\"mediatype\":\"texts\"," + metadata
                + "},\"files\":[" + files + "]}");
    }

    private static JsonObject json(String value) {
        return JsonParser.parseString(value).getAsJsonObject();
    }
}
