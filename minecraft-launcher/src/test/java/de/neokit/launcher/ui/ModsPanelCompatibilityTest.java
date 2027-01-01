package de.neokit.launcher.ui;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModsPanelCompatibilityTest {

    @Test
    void acceptsOnlyMatchingLoaderAndMinecraftVersion() {
        assertEquals(ModsPanel.CompatibilityState.COMPATIBLE,
                ModsPanel.evaluateCompatibility(
                        List.of("fabric"), List.of("1.21.1"), "Fabric", "1.21.1"));
        assertEquals(ModsPanel.CompatibilityState.INCOMPATIBLE,
                ModsPanel.evaluateCompatibility(
                        List.of("fabric"), List.of("1.21.1"), "forge", "1.21.1"));
        assertEquals(ModsPanel.CompatibilityState.INCOMPATIBLE,
                ModsPanel.evaluateCompatibility(
                        List.of("fabric"), List.of("1.21.1"), "fabric", "1.20.1"));
    }

    @Test
    void reportsUnknownWhenRequiredCompatibilityMetadataIsMissing() {
        assertEquals(ModsPanel.CompatibilityState.UNKNOWN,
                ModsPanel.evaluateCompatibility(List.of(), List.of("1.21.1"), "fabric", "1.21.1"));
        assertEquals(ModsPanel.CompatibilityState.UNKNOWN,
                ModsPanel.evaluateCompatibility(List.of("fabric"), List.of("1.21.1"), null, "1.21.1"));
    }
}
