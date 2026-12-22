package niwer.photon.util.email;

import java.util.regex.Pattern;

public class MailUtils {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@<>\\r\\n]+@[^\\s@<>\\r\\n]+\\.[^\\s@<>\\r\\n]{2,}$");

    private MailUtils() {}

    /**
     * Validates the syntax of the provided email address.
     * A valid email address must not exceed 254 characters and must match the standard email format.
     * The standard email format requires a local part, an "@" symbol, and a domain part with at least one dot.
     * 
     * @param email The email address to validate.
     * @return true if the email address is valid, false otherwise.
     */
    public static boolean isValidEmailSyntax(String email) {
        return email.length() <= 254 && EMAIL_PATTERN.matcher(email).matches();
    }

    /**
     * Checks if the provided URL is valid and starts with "http://", "https://", or "mailto:".
     * 
     * @param url The URL to check.
     * @return The same URL if it is valid.
     * @throws IllegalArgumentException if the URL is null or does not start with the required prefixes.
     */
    public static String checkedUrl(String url) {
        if (url == null || !url.matches("(?i)(https?://|mailto:)\\S+")) throw new IllegalArgumentException("Links must start with http://, https:// or mailto:");
        return url;
    }
}
