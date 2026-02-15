package padej.soup.base.util.other;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import lombok.Getter;
import padej.soup.core.server.ServerApi;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class RoleCache {
    private static final String API_URL = ServerApi.HTTP_API_URL;
    private static final long CACHE_DURATION = ServerApi.CACHE_DURATION_MS;
    private static final boolean SERVER_ENABLED = ServerApi.HTTP_API_ENABLED;

    @Getter
    private static final Map<String, String> roleCache = new ConcurrentHashMap<>();
    private static final Map<String, Long> cacheTimestamps = new ConcurrentHashMap<>();

    private static final Map<String, String> persistentRoleCache = new ConcurrentHashMap<>();

    @Getter
    private static Set<String> developers = new HashSet<>();
    @Getter
    private static Set<String> youtubers = new HashSet<>();
    @Getter
    private static Set<String> testers = new HashSet<>();
    @Getter
    private static Set<String> pasters = new HashSet<>();
    @Getter
    private static Set<String> crow = new HashSet<>();

    private static long lastFullRefresh = 0;
    private static final long FULL_REFRESH_INTERVAL = ServerApi.FULL_REFRESH_INTERVAL_MS;

    private static final long RECONNECT_INTERVAL_MS = 30_000;
    private static final long RECONNECT_BACKOFF_MAX_MS = 5 * 60_000;
    private static final AtomicBoolean serverAvailable = new AtomicBoolean(true);
    private static final AtomicBoolean reconnectionActive = new AtomicBoolean(false);
    private static final ScheduledExecutorService reconnectionScheduler = SERVER_ENABLED 
        ? Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "RoleCache-Reconnection");
            t.setDaemon(true);
            return t;
        })
        : null;
    private static long currentReconnectDelay = RECONNECT_INTERVAL_MS;

    private static final Set<String> FALLBACK_DEVS = Set.of("Winvi_", "winvi", "Padej_");
    private static final Set<String> FALLBACK_YTS = Set.of("TheTrix", "felonn", "NazarioQp");
    private static final Set<String> FALLBACK_TESTERS = Set.of("nomadvorga", "Nomadvorga", "NomadvorgaYT", "Fix88");
    private static final Set<String> FALLBACK_PASTERS = Set.of("NightlyFever", "Nightly", "Anim4ik", "Flerni", "FlerniV1", "FlerniV2");
    private static final Set<String> FALLBACK_CROW = Set.of("IcyCrow");

    static {
        developers.addAll(FALLBACK_DEVS);
        youtubers.addAll(FALLBACK_YTS);
        testers.addAll(FALLBACK_TESTERS);
        pasters.addAll(FALLBACK_PASTERS);
        crow.addAll(FALLBACK_CROW);

        updatePersistentCacheFromSets();

        clearCache();

        if (SERVER_ENABLED) {
            try {
                refreshAllRolesSync();
                serverAvailable.set(true);
            } catch (Exception e) {
                serverAvailable.set(false);
                startReconnectionTask();
            }
        }
    }

    public static String getUserRole(String username) {
        if (System.currentTimeMillis() - lastFullRefresh > FULL_REFRESH_INTERVAL) {
            refreshAllRolesAsync();
        }

        String cachedRole = roleCache.get(username);
        Long cacheTime = cacheTimestamps.get(username);

        if (cachedRole != null && cacheTime != null &&
            System.currentTimeMillis() - cacheTime < CACHE_DURATION) {
            return cachedRole;
        }

        String role = determineRoleFromSets(username);

        if (!role.equals("USER")) {
            persistentRoleCache.put(username, role);
        }

        if (role.equals("USER") && persistentRoleCache.containsKey(username)) {
            role = persistentRoleCache.get(username);
        }

        roleCache.put(username, role);
        cacheTimestamps.put(username, System.currentTimeMillis());

        return role;
    }

    public static CompletableFuture<String> fetchUserRoleFromServer(String username) {
        if (!SERVER_ENABLED) {
            return CompletableFuture.completedFuture(determineRoleFromSets(username));
        }

        return CompletableFuture.supplyAsync(() -> {
            try {
                URL url = new URL(API_URL + "/roles/user");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(3000);

                JsonObject json = new JsonObject();
                json.addProperty("username", username);

                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = json.toString().getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    try (BufferedReader br = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                        StringBuilder response = new StringBuilder();
                        String responseLine;
                        while ((responseLine = br.readLine()) != null) {
                            response.append(responseLine.trim());
                        }

                        JsonObject jsonResponse = JsonParser.parseString(response.toString()).getAsJsonObject();
                        String role = jsonResponse.get("role").getAsString();

                        roleCache.put(username, role);
                        cacheTimestamps.put(username, System.currentTimeMillis());

                        if (!role.equals("USER")) {
                            persistentRoleCache.put(username, role);
                        }

                        if (!serverAvailable.get()) {
                            onServerConnectionSuccess();
                        }

                        return role;
                    }
                }
            } catch (Exception e) {
                if (serverAvailable.get()) {
                    onServerConnectionFailure();
                }

                if (persistentRoleCache.containsKey(username)) {
                    return persistentRoleCache.get(username);
                }
            }

            String role = determineRoleFromSets(username);

            if (role.equals("USER") && persistentRoleCache.containsKey(username)) {
                role = persistentRoleCache.get(username);
            }

            return role;
        });
    }

    private static void refreshAllRolesSync() throws Exception {
        URL url = new URL(API_URL + "/roles");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);

        int responseCode = conn.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder response = new StringBuilder();
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    response.append(responseLine.trim());
                }

                JsonObject jsonResponse = JsonParser.parseString(response.toString()).getAsJsonObject();

                developers = jsonArrayToSet(jsonResponse.getAsJsonArray("developers"));
                youtubers = jsonArrayToSet(jsonResponse.getAsJsonArray("youtubers"));
                testers = jsonArrayToSet(jsonResponse.getAsJsonArray("testers"));
                pasters = jsonArrayToSet(jsonResponse.getAsJsonArray("pasters"));
                crow = jsonArrayToSet(jsonResponse.getAsJsonArray("crow"));

                updatePersistentCacheFromSets();

                lastFullRefresh = System.currentTimeMillis();

                roleCache.clear();
                cacheTimestamps.clear();
            }
        } else {
            throw new Exception("HTTP error code: " + responseCode);
        }
    }

    public static CompletableFuture<Void> refreshAllRolesAsync() {
        if (!SERVER_ENABLED) {
            return CompletableFuture.completedFuture(null);
        }

        return CompletableFuture.runAsync(() -> {
            try {
                refreshAllRolesSync();
                onServerConnectionSuccess();
            } catch (Exception e) {
                onServerConnectionFailure();
            }
        });
    }

    private static void startReconnectionTask() {
        if (!SERVER_ENABLED || reconnectionScheduler == null) {
            return;
        }

        if (!reconnectionActive.compareAndSet(false, true)) {
            return;
        }

        reconnectionScheduler.schedule(() -> {
            try {
                refreshAllRolesSync();
                onServerConnectionSuccess();
            } catch (Exception e) {
                onServerConnectionFailure();
            }
        }, currentReconnectDelay, TimeUnit.MILLISECONDS);
    }

    private static void onServerConnectionSuccess() {
        boolean wasUnavailable = !serverAvailable.getAndSet(true);
        if (wasUnavailable) {
            currentReconnectDelay = RECONNECT_INTERVAL_MS;
            reconnectionActive.set(false);
        }
    }

    private static void onServerConnectionFailure() {
        serverAvailable.set(false);

        currentReconnectDelay = Math.min(currentReconnectDelay * 2, RECONNECT_BACKOFF_MAX_MS);

        reconnectionActive.set(false);
        startReconnectionTask();
    }

    public static boolean isServerAvailable() {
        return serverAvailable.get();
    }

    public static void shutdown() {
        if (reconnectionScheduler != null && !reconnectionScheduler.isShutdown()) {
            reconnectionScheduler.shutdown();
            try {
                if (!reconnectionScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    reconnectionScheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                reconnectionScheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private static String determineRoleFromSets(String username) {
        if (containsIgnoreCase(developers, username)) {
            return "DEVELOPER";
        }
        if (containsIgnoreCase(youtubers, username)) {
            return "YOUTUBE";
        }
        if (containsIgnoreCase(testers, username)) {
            return "TESTER";
        }
        if (containsIgnoreCase(pasters, username)) {
            return "PASTER";
        }
        if (containsIgnoreCase(crow, username)) {
            return "CROW";
        }
        return "USER";
    }

    private static boolean containsIgnoreCase(Set<String> set, String username) {
        return set.stream().anyMatch(s -> s.equalsIgnoreCase(username));
    }

    private static void updatePersistentCacheFromSets() {
        for (String username : developers) {
            persistentRoleCache.put(username, "DEVELOPER");
        }
        for (String username : youtubers) {
            persistentRoleCache.put(username, "YOUTUBE");
        }
        for (String username : testers) {
            persistentRoleCache.put(username, "TESTER");
        }
        for (String username : pasters) {
            persistentRoleCache.put(username, "PASTER");
        }
        for (String username : crow) {
            persistentRoleCache.put(username, "CROW");
        }
    }

    private static Set<String> jsonArrayToSet(com.google.gson.JsonArray jsonArray) {
        Set<String> set = new HashSet<>();
        if (jsonArray != null) {
            jsonArray.forEach(element -> set.add(element.getAsString()));
        }
        return set;
    }

    public static void clearCache() {
        roleCache.clear();
        cacheTimestamps.clear();
    }

    public static void forceRefresh() {
        lastFullRefresh = 0;
        clearCache();
        refreshAllRolesAsync();
    }
}
