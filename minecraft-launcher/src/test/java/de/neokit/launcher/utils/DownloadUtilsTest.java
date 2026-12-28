package de.neokit.launcher.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DownloadUtilsTest {

    @Test
    void testUrlExists() {
        assertTrue(DownloadUtils.urlExists("https://example.com"));
        assertFalse(DownloadUtils.urlExists("https://example.com/nonexistent-page-404"));
    }
}