package niwer.photon.util.email;

/**
 * Colors of a mail.
 */
public enum MailTheme {
    LIGHT("#eef0f8", "#ffffff", "#f5f6fb", "#dde0ee", "#14162b", "#50546b", "#3d42c4", "#ffffff"),
    DARK("#000000", "#0d0d0d", "#161616", "#2a2a2a", "#f0f0f0", "#a0a0a0", "#d8b4fe", "#000000");

    final String background, card, panel, border, title, text, accent, onAccent;

    MailTheme(String background, String card, String panel, String border,
            String title, String text, String accent, String onAccent) {
        this.background = background;
        this.card = card;
        this.panel = panel;
        this.border = border;
        this.title = title;
        this.text = text;
        this.accent = accent;
        this.onAccent = onAccent;
    }
}