package niwer.photon.util.email;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import niwer.photon.util.OperatingSystem;
import niwer.photon.util.TranslationManager.Language;

/** Loads HTML files and replaces their {{placeholders}}. */
public final class MailTemplate {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*(\\w+)\\s*}}");

    /** Values available in every template. Change the look of all your mails here. */
    private static final Map<String, String> THEME = Map.of(
        "brandName", "Photon",
        "accentColor", "#3d42c4",
        "highlightColor", "#f2b705",
        "backgroundColor", "#eef0f8"
    );

    private MailTemplate() {}

    public static String render(String name, Language lang, Map<String, String> variables) {
        Map<String, String> values = new HashMap<>(THEME);
        values.putAll(variables);

        // Assumes Language is an enum such as EN, FR -> mail/en/, mail/fr/
        String folder = lang.name().toLowerCase(Locale.ROOT);
        String content = load("mail/" + folder + "/" + name + ".html");
        if(content == null) content = load("mail/en/" + name + ".html"); // Fallback language
        if(content == null) throw new IllegalArgumentException("Email template not found: " + name);

        String layout = load("mail/layout.html");
        if(layout == null) throw new IllegalStateException("mail/layout.html not found.");

        values.put("lang", folder);
        return fill(layout, values, fill(content, values, null));
    }

    /** Single pass: a value containing {{...}} is never expanded again. */
    private static String fill(String template, Map<String, String> values, String content) {
        return PLACEHOLDER.matcher(template).replaceAll(match -> {
            String key = match.group(1);
            if(content != null && key.equals("content")) return Matcher.quoteReplacement(content); // Trusted HTML

            String value = values.get(key);
            if(value == null) throw new IllegalArgumentException("Missing template variable: " + key);
            return Matcher.quoteReplacement(escape(value));
        });
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }

    private static String load(String path) {
        try(InputStream stream = OperatingSystem.loadFile(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Error loading email template: " + path, e);
        }
    }
}