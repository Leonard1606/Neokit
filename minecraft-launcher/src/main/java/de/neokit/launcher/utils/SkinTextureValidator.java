package de.neokit.launcher.utils;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;

public final class SkinTextureValidator {
    private static final long MAX_FILE_SIZE = 2L * 1024 * 1024;

    private SkinTextureValidator() {}

    public static void validate(Path path) throws IOException {
        long size = Files.size(path);
        if (size <= 0 || size > MAX_FILE_SIZE) {
            throw new IOException("Skin PNG must be between 1 byte and 2 MiB.");
        }

        try (ImageInputStream input = ImageIO.createImageInputStream(path.toFile())) {
            if (input == null) {
                throw new IOException("Could not read the selected image.");
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IOException("The selected file is not a supported PNG image.");
            }

            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (!"png".equalsIgnoreCase(reader.getFormatName())) {
                    throw new IOException("Skin files must be PNG images.");
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width != 64 || (height != 64 && height != 32)) {
                    throw new IOException("Skin PNG dimensions must be 64x64 or 64x32 pixels.");
                }
                if (reader.read(0) == null) {
                    throw new IOException("The selected PNG image could not be decoded.");
                }
            } finally {
                reader.dispose();
            }
        }
    }
}
