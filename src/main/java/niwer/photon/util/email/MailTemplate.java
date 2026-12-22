package niwer.photon.util.email;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import niwer.photon.util.OperatingSystem;
import niwer.photon.util.TranslationManager;
import niwer.photon.util.TranslationManager.Language;

/**
 * Builds the body of a mail as HTML.
 * Every value is escaped so passing untrusted input is safe.
 */
public final class MailTemplate {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}"); // Matches {{placeholder}} in the template
    private static final String TEMPLATE_PATH = "mail/mail_template.html";
     private static String template; // Read once, then kept in memory

    private final StringBuilder body = new StringBuilder();
    private final StringBuilder plain = new StringBuilder();
    private final Language lang;

    private boolean inRows;
    private MailTheme theme = MailTheme.LIGHT;

    private MailTemplate(Language lang) {
        this.lang = lang != null ? lang : Language.ENGLISH;
        
        /* Template loading */
        if (template != null) return; // Already loaded
        try (InputStream stream = OperatingSystem.loadFile(TEMPLATE_PATH)) {
            if (stream == null) throw new IllegalStateException("Email template not found: " + TEMPLATE_PATH);
            template = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Error loading email template: " + TEMPLATE_PATH, e);
        }
    }

    public static MailTemplate create(Language lang) { return new MailTemplate(lang); }

    public MailTemplate theme(MailTheme theme) {
        this.theme = theme;
        return this;
    }
    public MailTemplate title(String value) { return block("<h1>" + escape(value) + "</h1>", value); }

    public MailTemplate paragraph(String value) { return block("<p>" + escape(value).replace("\n", "<br>") + "</p>", value); }

    /**
     * Consecutive rows are grouped in the same table.
     */
    public MailTemplate row(String label, String value) {
        if (!inRows) body.append("<table>");
        inRows = true;
        body.append("<tr><th scope=\"row\">" + escape(label) + "</th><td>" + escape(value) + "</td></tr>");
        plain.append(label + ": " + value + "\n");
        return this;
    }

    public MailTemplate code(String value) { return block("<code>" + escape(value) + "</code>", value); }

    public MailTemplate button(String label, String url) {
        String link = "<a class=\"button\" href=\"" + escape(MailUtils.checkedUrl(url)) + "\">" + escape(label) + "</a>";
        return block("<p class=\"action\">" + link + "</p>", label + ": " + url);
    }

    public MailTemplate divider() { return block("<hr>", "---"); }

    public String toHtml() {
        if(body.isEmpty()) return ""; // If no content has been added, return an empty string instead of a template with empty body and footer.

        final Map<String, String> VALUES = Map.ofEntries(
            Map.entry("lang", lang.code()),
            Map.entry("scheme", theme == MailTheme.DARK ? "dark" : "light"),
            Map.entry("background", theme.background),
            Map.entry("card", theme.card),
            Map.entry("panel", theme.panel),
            Map.entry("border", theme.border),
            Map.entry("title", theme.title),
            Map.entry("text", theme.text),
            Map.entry("accent", theme.accent),
            Map.entry("onAccent", theme.onAccent),
            Map.entry("body", body + (inRows ? "</table>" : "")),
            Map.entry("footer", footer()));
        final String HTML_WITH_VAR = PLACEHOLDER.matcher(template).replaceAll(match -> Matcher.quoteReplacement(VALUES.get(match.group(1))));
        final String MINIFIED_HTML = HTML_WITH_VAR.replaceAll("\\s+", " ").replaceAll(">\\s+<", "><").trim();
        return MINIFIED_HTML;
    }

    private String footer() {
        StringBuilder html = new StringBuilder();
        footerLinks().forEach((label, url) -> html.append("<a href=\"" + escape(url) + "\">" + label + "</a>"));
        return html.toString();
    }

    private Map<String, String> footerLinks() {
        var links = new LinkedHashMap<String, String>(); // Keeps the display order
        links.put(TranslationManager.format(this.lang, "mail.template.website"), MailUtils.checkedUrl("https://niwer.dev"));
        links.put(TranslationManager.format(this.lang, "mail.template.terms"), MailUtils.checkedUrl("https://niwer.dev/legal"));
        links.put(TranslationManager.format(this.lang, "mail.template.privacy"), MailUtils.checkedUrl("https://niwer.dev/legal#privacy_policy"));
        return links;
    }

    private MailTemplate block(String html, String text) {
        if (inRows) {
            body.append("</table>");
            plain.append('\n');
            inRows = false;
        }
        body.append(html);
        plain.append(text + "\n\n");
        return this;
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }
}