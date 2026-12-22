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
}
