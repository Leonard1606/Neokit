package de.neokit.launcher.service;

import de.neokit.launcher.ui.SkinPreset;
import de.neokit.launcher.utils.ShutdownManager;
import de.neokit.launcher.utils.SkinTextureValidator;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

public final class MinecraftSkinService {
    private static final URI UPLOAD_URI = URI.create("https://api.minecraftservices.com/minecraft/profile/skins");

    private MinecraftSkinService() {}

    public static void upload(Path skinFile, SkinPreset.ModelType modelType, String accessToken)
            throws IOException, InterruptedException {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IOException("Sign in with a Microsoft account before uploading a skin.");
        }
        SkinTextureValidator.validate(skinFile);

        String boundary = "----NeoKitSkin" + UUID.randomUUID();
        String variant = modelType == SkinPreset.ModelType.SLIM ? "slim" : "classic";
        byte[] prefix = ("--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"variant\"\r\n\r\n"
                + variant + "\r\n"
                + "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] suffix = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder(UPLOAD_URI)
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .timeout(Duration.ofSeconds(30))
                .PUT(HttpRequest.BodyPublishers.concat(
                        HttpRequest.BodyPublishers.ofByteArray(prefix),
                        HttpRequest.BodyPublishers.ofFile(skinFile),
                        HttpRequest.BodyPublishers.ofByteArray(suffix)))
                .build();

        HttpResponse<Void> response = ShutdownManager.getInstance().getHttpClient().send(
                request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new SkinUploadException(response.statusCode());
        }
    }

    public static final class SkinUploadException extends IOException {
        private final int statusCode;

        public SkinUploadException(int statusCode) {
            super("Minecraft skin upload failed with HTTP " + statusCode + ".");
            this.statusCode = statusCode;
        }

        public int getStatusCode() {
            return statusCode;
        }
    }
}
