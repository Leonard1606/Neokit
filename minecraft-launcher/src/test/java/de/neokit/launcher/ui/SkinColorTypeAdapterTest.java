package de.neokit.launcher.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkinColorTypeAdapterTest {
    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(Color.class, new SkinColorTypeAdapter())
            .create();

    @Test
    void roundTripsArgbColorsAsHex() {
        Color color = new Color(0x80123456, true);

        String json = gson.toJson(color);

        assertEquals("\"#80123456\"", json);
        assertEquals(color, gson.fromJson(json, Color.class));
    }

    @Test
    void readsLegacyGsonColorObjects() {
        Color color = gson.fromJson("{\"value\":1193046}", Color.class);

        assertEquals(new Color(0x123456), color);
    }

    @Test
    void serializesColorInsideSkinPresetWithoutReflection() {
        SkinPreset preset = new SkinPreset(
                "custom_test", "Test Skin", "A test skin", "skin.png", new Color(0x7F12AB), false);

        String json = gson.toJson(preset);
        SkinPreset restored = gson.fromJson(json, SkinPreset.class);

        assertEquals(new Color(0x7F12AB), restored.getPreviewColor());
        assertTrue(json.contains("\"#FF7F12AB\""));
    }
}
