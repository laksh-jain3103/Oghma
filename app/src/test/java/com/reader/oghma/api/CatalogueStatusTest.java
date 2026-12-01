package com.reader.oghma.api;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;

public class CatalogueStatusTest {
    @Test
    public void recognizesMaintenancePageWithoutTreatingEveryServerErrorAsMaintenance() {
        assertEquals(CatalogueStatus.State.MAINTENANCE,
                CatalogueStatus.classify(CatalogueStatus.Endpoint.GUTENBERG_EPUB, false,
                        bytes("<title>Temporarily Down for Maintenance</title>")));
        assertEquals(CatalogueStatus.State.UNAVAILABLE,
                CatalogueStatus.classify(CatalogueStatus.Endpoint.GUTENBERG_EPUB, false,
                        bytes("<title>Bad gateway</title>")));
    }

    @Test
    public void verifiesBookAndCatalogueResponseTypes() {
        assertEquals(CatalogueStatus.State.AVAILABLE,
                CatalogueStatus.classify(CatalogueStatus.Endpoint.WIKISOURCE, true,
                        new byte[]{'P', 'K', 3, 4}));
        assertEquals(CatalogueStatus.State.UNAVAILABLE,
                CatalogueStatus.classify(CatalogueStatus.Endpoint.WIKISOURCE, true,
                        bytes("<html>Exporter home page</html>")));
        assertEquals(CatalogueStatus.State.AVAILABLE,
                CatalogueStatus.classify(CatalogueStatus.Endpoint.GUTENDEX, true,
                        bytes("{\"count\":1,\"results\":[]}")));
    }

    private byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
