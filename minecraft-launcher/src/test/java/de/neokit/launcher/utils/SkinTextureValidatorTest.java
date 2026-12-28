package de.neokit.launcher.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SkinTextureValidatorTest {
    @TempDir
    Path tempDir;

    @Test
    void acceptsSupportedSkinDimensions() throws IOException {
        Path modern = createPng("modern.png", 64, 64);
        Path legacy = createPng("legacy.png", 64, 32);

        assertDoesNotThrow(() -> SkinTextureValidator.validate(modern));
        assertDoesNotThrow(() -> SkinTextureValidator.validate(legacy));
    }

    @Test
    void rejectsWrongDimensionsAndNonPngFiles() throws IOException {
        Path wrongDimensions = createPng("wrong.png", 128, 128);
        Path notPng = tempDir.resolve("text.png");
        Path jpeg = tempDir.resolve("skin.jpg");
        Files.writeString(notPng, "not an image");
        ImageIO.write(new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB), "jpeg", jpeg.toFile());

        assertThrows(IOException.class, () -> SkinTextureValidator.validate(wrongDimensions));
        assertThrows(IOException.class, () -> SkinTextureValidator.validate(notPng));
        assertThrows(IOException.class, () -> SkinTextureValidator.validate(jpeg));
    }

    @Test
    void rejectsOversizedFiles() throws IOException {
        Path oversized = tempDir.resolve("oversized.png");
        Files.write(oversized, new byte[2 * 1024 * 1024 + 1]);

        assertThrows(IOException.class, () -> SkinTextureValidator.validate(oversized));
    }

    private Path createPng(String name, int width, int height) throws IOException {
        Path path = tempDir.resolve(name);
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", path.toFile());
        return path;
    }
}
