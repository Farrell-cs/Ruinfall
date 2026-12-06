package com.Ruinfall.frontend.network;

import com.Ruinfall.frontend.systems.GameSettings;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net.HttpMethods;
import com.badlogic.gdx.Net.HttpRequest;
import com.badlogic.gdx.Net.HttpResponse;
import com.badlogic.gdx.Net.HttpResponseListener;
import com.badlogic.gdx.net.HttpRequestBuilder;
import com.badlogic.gdx.net.HttpStatus;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Non-blocking HTTP client communicating with the Ruinfall Spring Boot backend.
 * Uses {@link Gdx#net} for asynchronous requests and marshals all callbacks safely onto
 * the LibGDX render thread via {@link Gdx#app#postRunnable(Runnable)}.
 * Fully headless-safe when {@code Gdx.net == null}.
 */
public class BackendApiClient {
    public static final String OFFLINE_MESSAGE = "Offline mode - scores won't be saved";
    private static final int TIMEOUT_MS = 4000;

    @FunctionalInterface
    private interface JsonObjectWriter {
        void write(JsonWriter writer) throws IOException;
    }

    private interface ResponseHandler {
        void handle(int status, String body);
    }

    public String getBaseUrl() {
        return GameSettings.getInstance().getBackendBaseUrl();
    }

    public void checkHealth(Consumer<Boolean> onResult) {
        if (onResult == null) return;
        send(get("/api/health"),
                (status, body) -> onResult.accept(status == HttpStatus.SC_OK),
                (msg, offline) -> onResult.accept(false));
    }

    public void register(
            String username,
            String password,
            Consumer<AuthResult> onSuccess,
            BiConsumer<String, Boolean> onError
    ) {
        HttpRequest request = postJson("/api/auth/register", serializeAuthPayload(username, password));
        send(request, (status, body) -> {
            if (status == HttpStatus.SC_CREATED || status == HttpStatus.SC_OK) {
                AuthResult res = parseAuthResult(body);
                if (onSuccess != null) onSuccess.accept(res);
            } else {
                String err = extractErrorMessage(body, "Registration failed (HTTP " + status + ")");
                if (onError != null) onError.accept(err, false);
            }
        }, onError);
    }

    public void login(
            String username,
            String password,
            Consumer<AuthResult> onSuccess,
            BiConsumer<String, Boolean> onError
    ) {
        HttpRequest request = postJson("/api/auth/login", serializeAuthPayload(username, password));
        send(request, (status, body) -> {
            if (status == HttpStatus.SC_OK) {
                AuthResult res = parseAuthResult(body);
                if (onSuccess != null) onSuccess.accept(res);
            } else {
                String fallback = (status == HttpStatus.SC_UNAUTHORIZED)
                        ? "Invalid username or password"
                        : ("Login failed (HTTP " + status + ")");
                String err = extractErrorMessage(body, fallback);
                if (onError != null) onError.accept(err, false);
            }
        }, onError);
    }

    public void submitTime(
            String playerId,
            String levelId,
            long completionTimeMs,
            Consumer<SubmitTimeResult> onSuccess,
            BiConsumer<String, Boolean> onError
    ) {
        long clampedMs = Math.max(1L, completionTimeMs);
        HttpRequest request = postJson("/api/leaderboard/submit",
                serializeSubmitTimePayload(playerId, levelId, clampedMs));
        send(request, (status, body) -> {
            if (status == HttpStatus.SC_CREATED || status == HttpStatus.SC_OK) {
                SubmitTimeResult res = parseSubmitTimeResult(body);
                if (onSuccess != null) onSuccess.accept(res);
            } else {
                String err = extractErrorMessage(body, "Time submit failed (HTTP " + status + ")");
                if (onError != null) onError.accept(err, false);
            }
        }, onError);
    }

    public void fetchLeaderboard(
            String levelId,
            int limit,
            String optionalPlayerId,
            Consumer<LeaderboardResult> onSuccess,
            BiConsumer<String, Boolean> onError
    ) {
        String encodedLevel = urlEncode(levelId);
        StringBuilder path = new StringBuilder();
        path.append("/api/leaderboard/").append(encodedLevel).append("?limit=").append(Math.max(1, limit));
        if (optionalPlayerId != null && !optionalPlayerId.isBlank()) {
            path.append("&playerId=").append(urlEncode(optionalPlayerId));
        }

        send(get(path.toString()), (status, body) -> {
            if (status == HttpStatus.SC_OK) {
                LeaderboardResult res = parseLeaderboardResult(body);
                if (onSuccess != null) onSuccess.accept(res);
            } else {
                String err = extractErrorMessage(body, "Leaderboard unavailable (HTTP " + status + ")");
                if (onError != null) onError.accept(err, false);
            }
        }, onError);
    }

    // ------------------------------------------------------------------ //
    //  JSON Serialization & Parsing Helpers (reflection-free for TeaVM)
    // ------------------------------------------------------------------ //

    private static String serializeJson(JsonObjectWriter writerCallback) {
        StringWriter sw = new StringWriter();
        try (JsonWriter writer = new JsonWriter(sw)) {
            writer.setOutputType(JsonWriter.OutputType.json);
            writer.object();
            writerCallback.write(writer);
            writer.pop();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to serialize JSON payload", e);
        }
        return sw.toString();
    }

    /**
     * Serializes login/register credentials to JSON without Java reflection.
     */
    public static String serializeAuthPayload(String username, String password) {
        return serializeJson(writer -> writer
                .name("username").value(username)
                .name("password").value(password));
    }

    /**
     * Serializes a leaderboard time-submission payload to JSON without Java reflection.
     */
    public static String serializeSubmitTimePayload(String playerId, String levelId, long completionTimeMs) {
        return serializeJson(writer -> writer
                .name("playerId").value(playerId)
                .name("levelId").value(levelId)
                .name("completionTimeMs").value(completionTimeMs));
    }

    public static AuthResult parseAuthResult(String body) {
        JsonValue root = new JsonReader().parse(body);
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("Invalid auth response JSON");
        }
        AuthResult res = new AuthResult();
        res.playerId = root.getString("playerId", null);
        res.username = root.getString("username", null);
        if (res.playerId == null || res.username == null) {
            throw new IllegalArgumentException("Missing playerId or username in auth response");
        }
        return res;
    }

    public static SubmitTimeResult parseSubmitTimeResult(String body) {
        JsonValue root = new JsonReader().parse(body);
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("Invalid submit-time response JSON");
        }
        SubmitTimeResult res = new SubmitTimeResult();
        res.entryId = root.getString("entryId", null);
        res.levelId = root.getString("levelId", "");
        res.completionTimeMs = root.getLong("completionTimeMs", 0L);
        res.personalBestMs = root.getLong("personalBestMs", res.completionTimeMs);
        res.isNewPersonalBest = root.has("isNewPersonalBest")
                ? root.getBoolean("isNewPersonalBest", false)
                : root.getBoolean("newPersonalBest", false);
        res.rank = root.getInt("rank", 0);
        return res;
    }

    public static LeaderboardResult parseLeaderboardResult(String body) {
        JsonValue root = new JsonReader().parse(body);
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("Invalid leaderboard response JSON");
        }
        LeaderboardResult res = new LeaderboardResult();
        res.levelId = root.getString("levelId", "");

        JsonValue entriesVal = root.get("entries");
        if (entriesVal != null && entriesVal.isArray()) {
            for (JsonValue item = entriesVal.child; item != null; item = item.next) {
                if (!item.isObject()) continue;
                LeaderboardEntry entry = new LeaderboardEntry();
                entry.rank = item.getInt("rank", 0);
                entry.playerId = item.getString("playerId", null);
                entry.username = item.getString("username", "Unknown");
                entry.completionTimeMs = item.getLong("completionTimeMs", 0L);
                entry.achievedAt = item.getString("achievedAt", null);
                res.entries.add(entry);
            }
        }

        JsonValue bestVal = root.get("playerBest");
        if (bestVal != null && bestVal.isObject()) {
            PersonalBest pb = new PersonalBest();
            pb.playerId = bestVal.getString("playerId", null);
            pb.username = bestVal.getString("username", "");
            pb.completionTimeMs = bestVal.getLong("completionTimeMs", 0L);
            pb.rank = bestVal.getInt("rank", 0);
            pb.achievedAt = bestVal.getString("achievedAt", null);
            res.playerBest = pb;
        }
        return res;
    }

    public static String extractErrorMessage(String body, String fallback) {
        if (body == null || body.isBlank()) {
            return fallback;
        }
        try {
            JsonValue root = new JsonReader().parse(body);
            if (root != null && root.isObject()) {
                String msg = root.getString("error", null);
                if (msg != null && !msg.isBlank()) {
                    return msg;
                }
                String alt = root.getString("message", null);
                if (alt != null && !alt.isBlank()) {
                    return alt;
                }
            }
        } catch (RuntimeException ignored) {
        }
        return fallback;
    }

    // ------------------------------------------------------------------ //
    //  Internal HTTP Plumbing
    // ------------------------------------------------------------------ //

    private HttpRequest get(String path) {
        return new HttpRequestBuilder().newRequest()
                .method(HttpMethods.GET)
                .url(getBaseUrl() + path)
                .timeout(TIMEOUT_MS)
                .build();
    }

    private HttpRequest postJson(String path, String jsonBody) {
        return new HttpRequestBuilder().newRequest()
                .method(HttpMethods.POST)
                .url(getBaseUrl() + path)
                .header("Content-Type", "application/json")
                .content(jsonBody)
                .timeout(TIMEOUT_MS)
                .build();
    }

    private void send(HttpRequest request, ResponseHandler onResponse, BiConsumer<String, Boolean> onError) {
        if (Gdx.net == null) {
            if (onError != null) {
                onError.accept(OFFLINE_MESSAGE, true);
            }
            return;
        }
        Gdx.net.sendHttpRequest(request, new HttpResponseListener() {
            @Override
            public void handleHttpResponse(HttpResponse response) {
                int status = response.getStatus().getStatusCode();
                String body = response.getResultAsString();
                onRenderThread(() -> {
                    try {
                        onResponse.handle(status, body);
                    } catch (RuntimeException e) {
                        if (onError != null) {
                            onError.accept("Unexpected backend response", false);
                        }
                    }
                });
            }

            @Override
            public void failed(Throwable t) {
                System.out.println("[BackendApiClient] Backend unreachable: " + (t != null ? t.getMessage() : "unknown"));
                onRenderThread(() -> {
                    if (onError != null) {
                        onError.accept(OFFLINE_MESSAGE, true);
                    }
                });
            }

            @Override
            public void cancelled() {
                onRenderThread(() -> {
                    if (onError != null) {
                        onError.accept("Request cancelled", false);
                    }
                });
            }
        });
    }

    private static void onRenderThread(Runnable task) {
        if (Gdx.app != null) {
            Gdx.app.postRunnable(task);
        } else {
            task.run();
        }
    }

    private static String urlEncode(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            int c = b & 0xFF;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '-' || c == '_' || c == '.' || c == '~') {
                sb.append((char) c);
            } else {
                sb.append('%');
                sb.append(Character.toUpperCase(Character.forDigit((c >> 4) & 0xF, 16)));
                sb.append(Character.toUpperCase(Character.forDigit(c & 0xF, 16)));
            }
        }
        return sb.toString();
    }
}
