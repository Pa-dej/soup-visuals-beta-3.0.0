package padej.soup.base.util.logger;

import lombok.extern.log4j.Log4j2;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

@Log4j2(topic = "Soup")
public class LoggerUtil {
    private static final String TEXT_COLOR = "\033[38;2;110;158;248m";
    private static final String TEXT_WITH_BG = "\033[38;2;255;255;255m";
    private static final String BG_SUCCESS = "\033[48;2;34;92;43m";
    private static final String BG_ERROR = "\033[48;2;122;41;54m";
    private static final String BG_WARNING = "\033[48;2;188;165;49m";

    private static final String PROTECTED_PREFIX = "[PROTECTED]";
    private static final AtomicReference<String> lastProtectedHash = new AtomicReference<>();
    private static final long INSTANCE_SEED = System.nanoTime() ^ System.currentTimeMillis();
    private static volatile boolean isInitialized = false;

    public static void info(Object message) {
        String formattedMessage = TEXT_WITH_BG + BG_SUCCESS + message + ConsoleColors.RESET;
        log.info(formattedMessage);
    }

    public static void info(Object message, Throwable exception) {
        String formattedMessage = TEXT_WITH_BG + BG_SUCCESS + message + ConsoleColors.RESET;
        log.info(formattedMessage, exception);
    }

    public static void info(String message, Object... args) {
        String formattedMessage = TEXT_WITH_BG + BG_SUCCESS + message + ConsoleColors.RESET;
        log.info(formattedMessage, args);
    }

    public static void warn(Object message) {
        String formattedMessage = TEXT_WITH_BG + BG_WARNING + message + ConsoleColors.RESET;
        log.warn(formattedMessage);
    }

    public static void warn(String message, Object... args) {
        String formattedMessage = TEXT_WITH_BG + BG_WARNING + message + ConsoleColors.RESET;
        log.warn(formattedMessage, args);
    }

    public static void error(Object message) {
        String formattedMessage = TEXT_WITH_BG + BG_ERROR + message + ConsoleColors.RESET;
        log.error(formattedMessage);
    }

    public static void error(Object message, Throwable exception) {
        String formattedMessage = TEXT_WITH_BG + BG_ERROR + message + ConsoleColors.RESET;
        log.error(formattedMessage, exception);
    }

    public static void error(String message, Object... args) {
        String formattedMessage = TEXT_WITH_BG + BG_ERROR + message + ConsoleColors.RESET;
        log.error(formattedMessage, args);
    }

    public static void log(Object message) {
        String formattedMessage = TEXT_COLOR + message + ConsoleColors.RESET;
        log.info(formattedMessage);
    }

    private static String computeHash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString().substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            return String.valueOf(input.hashCode() & 0x7FFFFFFF);
        }
    }

    private static String generateInitialHash() {
        String systemInfo = System.getProperty("java.version", "") +
                           System.getProperty("os.name", "") +
                           INSTANCE_SEED +
                           Runtime.getRuntime().availableProcessors();
        return computeHash(systemInfo);
    }

    private static synchronized void initializeProtectedLogging() {
        if (!isInitialized) {
            lastProtectedHash.set(generateInitialHash());
            isInitialized = true;
        }
    }

    public static void protectedInfo(Object message) {
        initializeProtectedLogging();
        String messageStr = String.valueOf(message);
        String currentHash = lastProtectedHash.get();
        long timestamp = System.currentTimeMillis();
        String newHash = computeHash(currentHash + messageStr + timestamp);

        String protectedMessage = String.format("%s %s [HASH:%s][PREV:%s][TIME:%d]",
                                               PROTECTED_PREFIX, messageStr, newHash, currentHash, timestamp);
        String formattedMessage = ConsoleColors.CLAUDE_PROTECT_TEXT + ConsoleColors.CLAUDE_PROTECT_BG + protectedMessage + ConsoleColors.RESET;

        lastProtectedHash.set(newHash);
        log.info(formattedMessage);
    }

    public static void protectedWarn(Object message) {
        initializeProtectedLogging();
        String messageStr = String.valueOf(message);
        String currentHash = lastProtectedHash.get();
        long timestamp = System.currentTimeMillis();
        String newHash = computeHash(currentHash + messageStr + timestamp);

        String protectedMessage = String.format("%s %s [HASH:%s][PREV:%s][TIME:%d]",
                                               PROTECTED_PREFIX, messageStr, newHash, currentHash, timestamp);
        String formattedMessage = ConsoleColors.CLAUDE_PROTECT_TEXT + ConsoleColors.CLAUDE_PROTECT_BG + protectedMessage + ConsoleColors.RESET;

        lastProtectedHash.set(newHash);
        log.warn(formattedMessage);
    }

    public static void protectedError(Object message) {
        initializeProtectedLogging();
        String messageStr = String.valueOf(message);
        String currentHash = lastProtectedHash.get();
        long timestamp = System.currentTimeMillis();
        String newHash = computeHash(currentHash + messageStr + timestamp);

        String protectedMessage = String.format("%s %s [HASH:%s][PREV:%s][TIME:%d]",
                                               PROTECTED_PREFIX, messageStr, newHash, currentHash, timestamp);
        String formattedMessage = ConsoleColors.CLAUDE_PROTECT_TEXT + ConsoleColors.CLAUDE_PROTECT_BG + protectedMessage + ConsoleColors.RESET;

        lastProtectedHash.set(newHash);
        log.error(formattedMessage);
    }
}
