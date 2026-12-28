package de.neokit.launcher.ui;

import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.awt.Color;
import java.io.IOException;
import java.util.Locale;

public final class SkinColorTypeAdapter extends TypeAdapter<Color> {
    @Override
    public void write(JsonWriter out, Color color) throws IOException {
        if (color == null) {
            out.nullValue();
            return;
        }
        out.value(String.format(Locale.ROOT, "#%08X", color.getRGB()));
    }

    @Override
    public Color read(JsonReader in) throws IOException {
        JsonToken token = in.peek();
        if (token == JsonToken.NULL) {
            in.nextNull();
            return null;
        }
        if (token == JsonToken.STRING) {
            return parseHex(in.nextString());
        }
        if (token == JsonToken.NUMBER) {
            return fromPackedColor(in.nextLong());
        }
        if (token == JsonToken.BEGIN_OBJECT) {
            return readLegacyColor(in);
        }
        throw new JsonParseException("Expected a skin color as a hex string or RGB value.");
    }

    private Color readLegacyColor(JsonReader in) throws IOException {
        Integer packedRgb = null;
        Integer red = null;
        Integer green = null;
        Integer blue = null;
        Integer alpha = null;

        in.beginObject();
        while (in.hasNext()) {
            String name = in.nextName();
            switch (name) {
                case "value" -> packedRgb = in.nextInt();
                case "r", "red" -> red = in.nextInt();
                case "g", "green" -> green = in.nextInt();
                case "b", "blue" -> blue = in.nextInt();
                case "a", "alpha" -> alpha = in.nextInt();
                default -> in.skipValue();
            }
        }
        in.endObject();

        if (packedRgb != null) {
            return new Color(packedRgb);
        }
        if (red != null && green != null && blue != null) {
            return new Color(red, green, blue, alpha == null ? 255 : alpha);
        }
        throw new JsonParseException("Legacy skin color object has no RGB value.");
    }

    private Color parseHex(String value) {
        String hex = value.startsWith("#") ? value.substring(1) : value;
        try {
            if (hex.length() == 6) {
                return new Color(Integer.parseInt(hex, 16));
            }
            if (hex.length() == 8) {
                return new Color((int) Long.parseLong(hex, 16), true);
            }
        } catch (NumberFormatException e) {
            throw new JsonParseException("Invalid skin color hex value: " + value, e);
        }
        throw new JsonParseException("Skin color hex value must have 6 or 8 digits.");
    }

    private Color fromPackedColor(long value) {
        if (value >= 0 && value <= 0xFFFFFFL) {
            return new Color((int) value);
        }
        return new Color((int) value, true);
    }
}
