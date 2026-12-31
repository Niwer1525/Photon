package niwer.photon.web.endpoints;

import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import io.javalin.http.Context;
import niwer.photon.util.GsonUtils;

public class EndpointUtils {

    /**
     * Get the visitor id from the request cookie, or null if not present or invalid.
     * 
     * @param handler The Javalin context for the request.
     * @param cookieName The name of the cookie to retrieve the visitor id from.
     * @return The visitor id, or null if not present or invalid.
     */
    public static String getVisitorId(Context handler, String cookieName) {
        final String VISITOR_ID = handler.cookie(cookieName);
        return isValidVisitorId(VISITOR_ID) ? VISITOR_ID : null;
    }

    /**
     * Get the visitor id from the request cookie, or create a new one if not present or invalid.
     * 
     * @param handler The Javalin context for the request.
     * @param cookieName The name of the cookie to retrieve or create the visitor id from.
     * @return The visitor id, either retrieved from the cookie or newly generated.
     */
    public static String getOrCreateVisitorId(Context handler, String cookieName) {
        return getOrCreateVisitorId(handler, cookieName, 31_536_000);
    }

    /**
     * Get or create a visitor id cookie with a custom lifetime.
     *
     * @param handler The Javalin context for the request.
     * @param cookieName The name of the cookie to retrieve or create.
     * @param maxAgeSeconds The cookie lifetime in seconds.
     * @return The visitor id, either retrieved from the cookie or newly generated.
     */
    public static String getOrCreateVisitorId(Context handler, String cookieName, int maxAgeSeconds) {
        if (maxAgeSeconds < 1) throw new IllegalArgumentException("Cookie max age must be positive.");

        final String EXISTING_ID = getVisitorId(handler, cookieName);
        if (EXISTING_ID != null) return EXISTING_ID;

        final String VISITOR_ID = UUID.randomUUID().toString();
        final boolean SECURE = "https".equalsIgnoreCase(handler.scheme());
        final String SAME_SITE = SECURE ? "SameSite=None; Secure" : "SameSite=Lax";
        handler.res().addHeader("Set-Cookie", cookieName + "=" + VISITOR_ID + "; HttpOnly; Path=/blog/posts; Max-Age=" + maxAgeSeconds + "; " + SAME_SITE);
        return VISITOR_ID;
    }
    
    private static boolean isValidVisitorId(String visitorId) {
        if (visitorId == null) return false;
        try {
            return UUID.fromString(visitorId).toString().equalsIgnoreCase(visitorId);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Returns the first non-blank string from the provided array of strings.
     * 
     * @param values An array of strings to check for non-blank values
     * @return The first non-blank string, or null if all are blank or null
     */
    public static String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String value : values) {
            if (value != null && !value.isBlank()) return value;
        }
        return null;
    }

    /**
     * Parses the raw JSON body of an HTTP request into a Map<String, Object>. If the body is null or blank, an empty map is returned.
     * If parsing fails, an empty map is also returned.
     * 
     * @param rawBody The raw JSON string from the HTTP request body
     * @return A Map<String, Object> representing the parsed JSON body, or an empty map if parsing fails or the body is blank
     */
    public static Map<String, Object> parseBody(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) return Map.of();

        try {
            final var TYPE = new TypeToken<Map<String, Object>>() {}.getType();
            final Map<String, Object> PARSED = GsonUtils.GSON.fromJson(rawBody, TYPE);
            
            return PARSED == null ? Map.of() : PARSED;
        } catch (Exception e) {
            return Map.of();
        }
    }

    public static JsonObject readBody(Context handler) {
        try {
            return GsonUtils.GSON.fromJson(handler.body(), JsonObject.class);
        } catch (Exception ignored) {
            return new JsonObject();
        }
    }

    /**
     * Retrieves a string value from the request body, query parameters, or form parameters based on the provided keys.
     * The method checks each key in order and returns the first non-blank value found.
     * 
     * @param handler The Javalin Context object representing the incoming request and response
     * @param body The parsed request body as a Map<String, Object>
     * @param keys The keys to look for in the request body, query parameters, and form parameters
     * @return The first non-blank string value found for the provided keys, or null if none are found
     */
    public static String getString(Context handler, Map<String, Object> body, String... keys) {
        for (String key : keys) {
            final String FORM_VALUE = handler.formParam(key);
            if (FORM_VALUE != null && !FORM_VALUE.isBlank()) return FORM_VALUE;

            final String QUERY_VALUE = handler.queryParam(key);
            if (QUERY_VALUE != null && !QUERY_VALUE.isBlank()) return QUERY_VALUE;

            final Object BODY_VALUE = body.get(key);
            if (BODY_VALUE != null) {
                final String VALUE = String.valueOf(BODY_VALUE).trim();
                if (!VALUE.isBlank()) return VALUE;
            }
        }
        return null;
    }

    //TODO: We may use Javalin's built-in cookie handling methods instead of manually constructing the Set-Cookie header. This would simplify the code and reduce potential errors in cookie formatting.
    /**
     * Sets a cookie in the HTTP response with the specified parameters.
     * 
     * @param handler The Javalin Context object representing the incoming request and response
     * @param name The name of the cookie to set
     * @param value The value of the cookie to set
     * @param maxAgeSeconds The maximum age of the cookie in seconds
     * @param httpOnly Whether the cookie should be marked as HttpOnly (true) or not (false)
     */
    public static void setCookie(Context handler, String name, String value, long maxAgeSeconds, boolean httpOnly) {
        final String COOKIE = name + "=" + value
            + "; Path=/; Max-Age=" + maxAgeSeconds
            + "; Secure; SameSite=Strict"
            + (httpOnly ? "; HttpOnly" : "");
        handler.res().addHeader("Set-Cookie", COOKIE);
    }

    /**
     * Deletes a cookie by setting its value to an empty string and its max age to 0, effectively instructing the browser to remove it.
     * 
     * @param handler The Javalin Context object representing the incoming request and response
     * @param name The name of the cookie to delete
     * @param httpOnly Whether the cookie should be marked as HttpOnly (true) or not (false) when deleting it
     */
    public static void deleteCookie(Context handler, String name, boolean httpOnly) {
        setCookie(handler, name, "", 0, httpOnly);
    }
}
