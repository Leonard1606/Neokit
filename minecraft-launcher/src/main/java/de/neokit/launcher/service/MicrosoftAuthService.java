package de.neokit.launcher.service;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.neokit.launcher.framework.ServiceRegistry;
import de.neokit.launcher.ui.BrowserChooser;
import de.neokit.launcher.utils.NeoKitLogger;
import de.neokit.launcher.utils.ShutdownManager;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class MicrosoftAuthService {

    private static final String MS_CLIENT_ID = "00000000402b5328";
    private static final String MS_AUTH_URL = "https://login.live.com/oauth20_connect.srf";
    private static final String MS_TOKEN_URL = "https://login.live.com/oauth20_token.srf";
    private static final String XBL_AUTH_URL = "https://user.auth.xboxlive.com/user/authenticate";
    private static final String XSTS_AUTH_URL = "https://xsts.auth.xboxlive.com/xsts/authorize";
    private static final String MC_LOGIN_URL = "https://api.minecraftservices.com/authentication/login_with_xbox";
    private static final String MC_PROFILE_URL = "https://api.minecraftservices.com/minecraft/profile";

    private static final int MAX_RETRIES = 3;
    private static final long BASE_RETRY_DELAY_MS = 1000;
    private static final int MAX_FLOW_ATTEMPTS = 3;
    private static final int BLOCKED_POLL_THRESHOLD = 5;
    private static final long MAX_SYSTEM_TIME_DRIFT_SECONDS = 300;

    private final HttpClient httpClient = ShutdownManager.getInstance().getHttpClient();
    private final ConfigService config;

    public MicrosoftAuthService() {
        this.config = ServiceRegistry.getInstance().get(ConfigService.class);
        ServiceRegistry.getInstance().register(MicrosoftAuthService.class, this);
    }

    public static class XblAuthResult {
        public final String token;
        public final String userHash;
        public XblAuthResult(String token, String userHash) {
            this.token = token;
            this.userHash = userHash;
        }
    }

    public static class DeviceCodeResult {
        public final String userCode;
        public final String verificationUri;
        public final String deviceCode;
        public final int expiresIn;
        public final int interval;

        public DeviceCodeResult(String userCode, String verificationUri, String deviceCode, int expiresIn, int interval) {
            this.userCode = userCode;
            this.verificationUri = verificationUri;
            this.deviceCode = deviceCode;
            this.expiresIn = expiresIn;
            this.interval = interval;
        }
    }

    public static class AuthResult {
        public final boolean success;
        public final String username;
        public final String uuid;
        public final String mcAccessToken;
        public final String refreshToken;
        public final String error;

        public AuthResult(boolean success, String username, String uuid, String mcAccessToken,
                          String refreshToken, String error) {
            this.success = success;
            this.username = username;
            this.uuid = uuid;
            this.mcAccessToken = mcAccessToken;
            this.refreshToken = refreshToken;
            this.error = error;
        }
    }

    private static class TokenPollResult {
        final String accessToken;
        final String refreshToken;

        TokenPollResult(String accessToken, String refreshToken) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
        }
    }

    public boolean checkSystemTime() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://login.live.com"))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .timeout(Duration.ofSeconds(10))
                    .build();

            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            String dateHeader = response.headers().firstValue("Date").orElse(null);
            if (dateHeader == null) return true;

            Instant serverTime = Instant.from(
                    DateTimeFormatter.RFC_1123_DATE_TIME.withLocale(Locale.US)
                            .withZone(ZoneId.of("GMT"))
                            .parse(dateHeader));
            Instant localTime = Instant.now();
            long drift = Math.abs(localTime.getEpochSecond() - serverTime.getEpochSecond());

            if (drift > MAX_SYSTEM_TIME_DRIFT_SECONDS) {
                NeoKitLogger.warning("System clock drift detected: " + drift
                        + "s from Microsoft server time. Auth may fail.");
                return false;
            }
            return true;
        } catch (Exception e) {
            NeoKitLogger.warning("Could not validate system time: " + e.getMessage());
            return true;
        }
    }

    public void openBrowser(String url) {
        BrowserChooser.open(url);
    }

    public DeviceCodeResult requestDeviceCode() throws IOException, InterruptedException {
        if (!checkSystemTime()) {
            throw new IOException("System clock is out of sync with Microsoft servers. "
                    + "Enable automatic time in Windows and try again.");
        }

        String body = "client_id=" + urlEncode(MS_CLIENT_ID)
                + "&scope=" + urlEncode("XboxLive.signin offline_access")
                + "&response_type=device_code";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(MS_AUTH_URL))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .timeout(Duration.ofSeconds(15))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();

        if (json.has("error")) {
            throw new IOException("Device code request failed: "
                    + json.get("error_description").getAsString());
        }

        return new DeviceCodeResult(
                json.get("user_code").getAsString(),
                json.get("verification_uri").getAsString(),
                json.get("device_code").getAsString(),
                json.get("expires_in").getAsInt(),
                json.get("interval").getAsInt()
        );
    }

    public AuthResult executeDeviceCodeFlow(DeviceCodeResult deviceCodeResult, Callback callback) {
        return executeDeviceCodeFlow(deviceCodeResult, callback, 0);
    }

    private AuthResult executeDeviceCodeFlow(DeviceCodeResult deviceCodeResult, Callback callback, int attempt) {
        try {
            callback.onDeviceCode(deviceCodeResult);
            openBrowser(deviceCodeResult.verificationUri);
            copyToClipboard(deviceCodeResult.userCode);
            callback.onStatus("Code copied: " + deviceCodeResult.userCode + " - Opening browser...");

            TokenPollResult tokens = pollMsToken(deviceCodeResult, callback);

            callback.onStatus("Authenticating with Xbox Live...");
            XblAuthResult xblResult = exchangeForXboxLiveToken(tokens.accessToken);

            callback.onStatus("Authenticating with XSTS...");
            String xstsToken = exchangeForXSTSToken(xblResult.token);

            callback.onStatus("Authenticating with Minecraft Services...");
            JsonObject mcAuth = exchangeForMinecraftToken(xstsToken, xblResult.userHash);
            String mcAccessToken = mcAuth.get("access_token").getAsString();

            callback.onStatus("Fetching Minecraft profile...");
            JsonObject profile = fetchMinecraftProfile(mcAccessToken);
            String username = profile.get("name").getAsString();
            String uuid = formatUUID(profile.get("id").getAsString());

            String skinUrl = extractSkinUrl(profile);
            if (skinUrl != null) {
                config.setSkinUrl(skinUrl);
            }

            config.setRefreshToken(tokens.refreshToken != null ? tokens.refreshToken : "");
            config.setAccessToken(mcAccessToken);
            config.setUsername(username);
            config.setUUID(uuid);
            config.setAuthMode("online");

            NeoKitLogger.info("Microsoft auth successful for: " + username);
            callback.onStatus("Login successful: " + username);

            return new AuthResult(true, username, uuid, mcAccessToken, tokens.refreshToken, null);

        } catch (Exception e) {
            String message = e.getMessage();
            if (message == null) message = "Unknown error";

            boolean isExpired = message.contains("expired") || message.contains("Timeout");

            if (isExpired && attempt + 1 < MAX_FLOW_ATTEMPTS) {
                NeoKitLogger.warning("Device code expired (attempt " + (attempt + 1)
                        + "/" + MAX_FLOW_ATTEMPTS + "), requesting new code...");
                callback.onStatus("Code expired, requesting new code... (attempt "
                        + (attempt + 1) + "/" + MAX_FLOW_ATTEMPTS + ")");
                try {
                    DeviceCodeResult newCode = requestDeviceCode();
                    return executeDeviceCodeFlow(newCode, callback, attempt + 1);
                } catch (Exception restartError) {
                    return new AuthResult(false, null, null, null, null,
                            "Login failed after " + MAX_FLOW_ATTEMPTS + " attempts: "
                                    + restartError.getMessage());
                }
            }

            NeoKitLogger.error("Microsoft auth failed", e);
            if (message.contains("invalid_grant")) {
                message = "Login expired or invalid. Please try again.";
            }
            if (message.contains("declined")) {
                message = "Login was declined.";
            }
            return new AuthResult(false, null, null, null, null, message);
        }
    }

    public AuthResult refreshSession() {
        String refreshToken = config.getRefreshToken();
        if (refreshToken == null || refreshToken.isEmpty()) {
            return new AuthResult(false, null, null, null, null,
                    "No refresh token available. Please log in again.");
        }

        Exception lastError = null;
        long delay = BASE_RETRY_DELAY_MS;

        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            try {
                if (attempt > 0) {
                    Thread.sleep(delay);
                    delay *= 2;
                    NeoKitLogger.info("Retrying session refresh (attempt " + (attempt + 1) + ")...");
                }

                String body = "client_id=" + urlEncode(MS_CLIENT_ID)
                        + "&grant_type=refresh_token"
                        + "&refresh_token=" + urlEncode(refreshToken)
                        + "&scope=" + urlEncode("XboxLive.signin offline_access");

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(MS_TOKEN_URL))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .timeout(Duration.ofSeconds(15))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();

                String error = json.has("error") ? json.get("error").getAsString() : null;
                if (error != null) {
                    if ("invalid_grant".equals(error)) {
                        config.setRefreshToken("");
                        config.setAccessToken("");
                        return new AuthResult(false, null, null, null, null,
                                "Session expired. Please log in again.");
                    }
                    throw new IOException("Token refresh failed: " + error
                            + " - " + json.get("error_description").getAsString());
                }

                if (!json.has("access_token")) {
                    throw new IOException("Token refresh returned no access_token");
                }

                String msAccessToken = json.get("access_token").getAsString();
                String newRefreshToken = json.has("refresh_token")
                        ? json.get("refresh_token").getAsString()
                        : refreshToken;

                config.setRefreshToken(newRefreshToken);

                XblAuthResult xblResult = exchangeForXboxLiveToken(msAccessToken);
                String xstsToken = exchangeForXSTSToken(xblResult.token);
                JsonObject mcAuth = exchangeForMinecraftToken(xstsToken, xblResult.userHash);
                String mcAccessToken = mcAuth.get("access_token").getAsString();

                JsonObject profile = fetchMinecraftProfile(mcAccessToken);
                String username = profile.get("name").getAsString();
                String uuid = formatUUID(profile.get("id").getAsString());

                String skinUrl = extractSkinUrl(profile);
                if (skinUrl != null) {
                    config.setSkinUrl(skinUrl);
                }

                config.setAccessToken(mcAccessToken);
                config.setUsername(username);
                config.setUUID(uuid);
                config.setAuthMode("online");

                NeoKitLogger.info("Session refreshed for: " + username);
                return new AuthResult(true, username, uuid, mcAccessToken, newRefreshToken, null);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return new AuthResult(false, null, null, null, null,
                        "Session refresh interrupted");
            } catch (Exception e) {
                lastError = e;
                NeoKitLogger.warning("Session refresh attempt " + (attempt + 1)
                        + " failed: " + e.getMessage());
            }
        }

        NeoKitLogger.error("Session refresh failed after " + MAX_RETRIES + " attempts", lastError);
        String message = lastError != null ? lastError.getMessage() : "unknown error";
        if (message.contains("invalid_grant")) {
            config.setRefreshToken("");
            config.setAccessToken("");
            message = "Session expired. Please log in again.";
        }
        return new AuthResult(false, null, null, null, null,
                "Session refresh failed: " + message);
    }

    private TokenPollResult pollMsToken(DeviceCodeResult deviceCodeResult, Callback callback) throws Exception {
        int elapsed = 0;
        int interval = Math.max(deviceCodeResult.interval, 5);
        int consecutiveErrors = 0;

        while (elapsed < deviceCodeResult.expiresIn) {
            Thread.sleep(interval * 1000L);
            elapsed += interval;

            String body = "client_id=" + urlEncode(MS_CLIENT_ID)
                    + "&grant_type=urn:ietf:params:oauth:grant-type:device_code"
                    + "&device_code=" + urlEncode(deviceCodeResult.deviceCode);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(MS_TOKEN_URL))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .timeout(Duration.ofSeconds(15))
                    .build();

            HttpResponse<String> response;
            try {
                response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                consecutiveErrors = 0;
            } catch (Exception e) {
                consecutiveErrors++;
                if (consecutiveErrors >= BLOCKED_POLL_THRESHOLD) {
                    callback.onStatus("Connection blocked? Check firewall/network settings.");
                    throw new Exception("Polling blocked after " + consecutiveErrors
                            + " consecutive connection errors (firewall/network issue?)");
                }
                callback.onStatus("Connection error, retrying... (" + consecutiveErrors + "/"
                        + BLOCKED_POLL_THRESHOLD + ")");
                continue;
            }

            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();

            if (json.has("access_token")) {
                String accessToken = json.get("access_token").getAsString();
                String refreshToken = json.has("refresh_token")
                        ? json.get("refresh_token").getAsString() : null;
                return new TokenPollResult(accessToken, refreshToken);
            }

            if (json.has("error")) {
                String error = json.get("error").getAsString();
                switch (error) {
                    case "authorization_pending":
                        callback.onStatus("Waiting for you to log in... (" + elapsed + "s)");
                        break;
                    case "slow_down":
                        interval = json.has("interval")
                                ? json.get("interval").getAsInt() : interval + 5;
                        callback.onStatus("Slow down, waiting... (" + elapsed + "s)");
                        break;
                    case "authorization_declined":
                        throw new Exception("Login was declined");
                    case "expired_token":
                        throw new Exception("Device code expired after " + elapsed + "s");
                    default:
                        throw new Exception("Microsoft auth error: " + error);
                }
            }
        }

        throw new Exception("Device code expired after " + deviceCodeResult.expiresIn + " seconds");
    }

    private XblAuthResult exchangeForXboxLiveToken(String msAccessToken) throws Exception {
        JsonObject props = new JsonObject();
        props.addProperty("AuthMethod", "RPS");
        props.addProperty("SiteName", "user.auth.xboxlive.com");
        props.addProperty("RpsTicket", "d=" + msAccessToken);

        JsonObject relyingParty = new JsonObject();
        relyingParty.addProperty("RelyingParty", "http://auth.xboxlive.com");
        relyingParty.addProperty("TokenType", "JWT");
        relyingParty.add("Properties", props);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(XBL_AUTH_URL))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(relyingParty.toString()))
                .timeout(Duration.ofSeconds(15))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        JsonObject json;
        try {
            json = JsonParser.parseString(response.body()).getAsJsonObject();
        } catch (Exception e) {
            throw new Exception("XBL auth returned non-JSON: " + response.body());
        }

        if (!json.has("Token")) {
            throw new Exception("Xbox Live auth failed: " + response.body());
        }

        String token = json.get("Token").getAsString();
        String userHash = json.getAsJsonObject("DisplayClaims")
                .getAsJsonArray("xui")
                .get(0).getAsJsonObject()
                .get("uhs").getAsString();

        return new XblAuthResult(token, userHash);
    }

    private String exchangeForXSTSToken(String xblToken) throws Exception {
        JsonObject props = new JsonObject();
        props.addProperty("SandboxId", "RETAIL");
        JsonArray userTokens = new JsonArray();
        userTokens.add(xblToken);
        props.add("UserTokens", userTokens);

        JsonObject relyingParty = new JsonObject();
        relyingParty.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
        relyingParty.addProperty("TokenType", "JWT");
        relyingParty.add("Properties", props);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(XSTS_AUTH_URL))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(relyingParty.toString()))
                .timeout(Duration.ofSeconds(15))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        JsonObject json;
        try {
            json = JsonParser.parseString(response.body()).getAsJsonObject();
        } catch (Exception e) {
            throw new Exception("XSTS auth returned non-JSON: " + response.body());
        }

        if (!json.has("Token")) {
            if (json.has("XErr")) {
                String xerr = json.get("XErr").getAsString();
                String reason;
                switch (xerr) {
                    case "2148916233": reason = "No Xbox account found. Please create one."; break;
                    case "2148916235": reason = "Xbox Live is not available in your region."; break;
                    case "2148916236": reason = "Child account requires parental consent."; break;
                    case "2148916237": reason = "Account needs to be converted to a Microsoft account."; break;
                    case "2148916238": reason = "Account is banned by Xbox."; break;
                    default: reason = "Unknown XSTS error (XErr=" + xerr + ")"; break;
                }
                throw new Exception("XSTS auth failed: " + reason);
            }
            throw new Exception("XSTS auth failed: " + response.body());
        }

        return json.get("Token").getAsString();
    }

    private JsonObject exchangeForMinecraftToken(String xstsToken, String userHash) throws Exception {
        String identityToken = "XBL3.0 x=" + userHash + ";" + xstsToken;
        JsonObject body = new JsonObject();
        body.addProperty("identityToken", identityToken);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(MC_LOGIN_URL))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .timeout(Duration.ofSeconds(15))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        JsonObject json;
        try {
            json = JsonParser.parseString(response.body()).getAsJsonObject();
        } catch (Exception e) {
            throw new Exception("MC login returned non-JSON: " + response.body());
        }

        if (!json.has("access_token")) {
            throw new Exception("Minecraft auth failed: " + response.body());
        }

        return json;
    }

    private JsonObject fetchMinecraftProfile(String mcAccessToken) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(MC_PROFILE_URL))
                .header("Authorization", "Bearer " + mcAccessToken)
                .header("Accept", "application/json")
                .GET()
                .timeout(Duration.ofSeconds(15))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 404) {
            throw new Exception("No Minecraft profile found. Do you own the game?");
        }

        if (response.statusCode() != 200) {
            throw new Exception("Failed to fetch profile: " + response.body());
        }

        JsonObject json;
        try {
            json = JsonParser.parseString(response.body()).getAsJsonObject();
        } catch (Exception e) {
            throw new Exception("Profile returned non-JSON: " + response.body());
        }

        return json;
    }

    private String formatUUID(String uuidNoDashes) {
        if (uuidNoDashes.length() == 32) {
            return uuidNoDashes.substring(0, 8) + "-"
                    + uuidNoDashes.substring(8, 12) + "-"
                    + uuidNoDashes.substring(12, 16) + "-"
                    + uuidNoDashes.substring(16, 20) + "-"
                    + uuidNoDashes.substring(20);
        }
        return uuidNoDashes;
    }

    private String extractSkinUrl(JsonObject profile) {
        try {
            if (profile.has("skins")) {
                JsonArray skins = profile.getAsJsonArray("skins");
                for (int i = 0; i < skins.size(); i++) {
                    JsonObject skin = skins.get(i).getAsJsonObject();
                    if (skin.has("state") && skin.get("state").getAsString().equals("ACTIVE")
                            && skin.has("url")) {
                        return skin.get("url").getAsString();
                    }
                }
                if (skins.size() > 0) {
                    JsonObject firstSkin = skins.get(0).getAsJsonObject();
                    if (firstSkin.has("url")) {
                        return firstSkin.get("url").getAsString();
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private void copyToClipboard(String text) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        } catch (Exception ignored) {}
    }

    public interface Callback {
        void onStatus(String status);
        default void onDeviceCode(DeviceCodeResult deviceCode) {}
    }
}
