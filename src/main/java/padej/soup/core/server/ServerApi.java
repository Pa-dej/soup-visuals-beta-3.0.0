package padej.soup.core.server;

/**
 * Server API implementation removed.
 * This client does not contain server connection code.
 */
public class ServerApi {
    
    public static final String HTTP_API_URL = "";
    public static final boolean HTTP_API_ENABLED = false;
    public static final long CACHE_DURATION_MS = 60 * 1000;
    public static final long FULL_REFRESH_INTERVAL_MS = 5 * 60 * 1000;

    private boolean running = false;

    public void start() {
        // Server connection code removed
    }

    public void stop() {
        // Server connection code removed
    }

    public boolean isRunning() {
        return running;
    }
}
