package com.niwer.util.mail;

import java.io.File;
import java.io.FileWriter;

import niwer.lumen.Console;
import niwer.photon.Directories;
import niwer.photon.util.TranslationManager;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.util.email.MailTemplate;
import niwer.photon.util.email.MailTheme;

public class MailTemplateTest {

    public static void main(String[] args) {
        TranslationManager.loadAllLanguages("lang");
        Directories.load();

        final Language LANGUAGE = Language.ENGLISH; // Change this to test different languages
        final MailTheme THEME = MailTheme.DARK; // Change this to test different themes
        final String USERNAME = "JohnDoe";
        final String EMAIL = "john.doe@example.com";

        final var FULL_TEMPLATE = MailTemplate.create(LANGUAGE)
            .theme(THEME)
            .title("Full Mail Template Test")
            .paragraph("This is a test of the full mail template with various components.")
            .button("MY_BUTTON", "https://example.com")
            .row("Your Username", USERNAME)
            .row("Your Email", EMAIL)
            .paragraph("This is a test of the full mail template with various components.")
            .divider()
            .paragraph("This is a test of the full mail template with various components.")
            .divider()
            .code("package com.example; \n public class Test {}")
            .toHtml();
        writeToFile("full_template.html", FULL_TEMPLATE);

        final var WELCOME = MailTemplate.create(LANGUAGE)
            .theme(THEME)
            .title(TranslationManager.format(LANGUAGE, "mail.welcome.tile"))
            .paragraph(TranslationManager.format(LANGUAGE, "mail.welcome.first_paragraph", USERNAME))
            .row(TranslationManager.format(LANGUAGE, "mail.welcome.username_row"), USERNAME)
            .row(TranslationManager.format(LANGUAGE, "mail.welcome.email_row"), EMAIL)
            .paragraph(TranslationManager.format(LANGUAGE, "mail.welcome.second_paragraph", Directories.config().support_email))
            .paragraph(TranslationManager.format(LANGUAGE, "mail.welcome.third_paragraph"))
            .toHtml();
        writeToFile("welcome.html", WELCOME);

        final var DELETE_ACCOUNT = MailTemplate.create(LANGUAGE)
            .theme(THEME)
            .title(TranslationManager.format(LANGUAGE, "mail.delete_account.title"))
            .paragraph(TranslationManager.format(LANGUAGE, "mail.delete_account.first_paragraph", USERNAME))
            .paragraph(TranslationManager.format(LANGUAGE, "mail.delete_account.second_paragraph", Directories.config().support_email))
            .toHtml();
        writeToFile("delete_account.html", DELETE_ACCOUNT);

        final var DISABLE_2FA = MailTemplate.create(LANGUAGE)
            .theme(THEME)
            .title(TranslationManager.format(LANGUAGE, "mail.disable_2fa.title"))
            .paragraph(TranslationManager.format(LANGUAGE, "mail.disable_2fa.first_paragraph", USERNAME, Directories.config().support_email))
            .toHtml();
        writeToFile("disable_2fa.html", DISABLE_2FA);

        final var ENABLE_2FA = MailTemplate.create(LANGUAGE)
            .theme(THEME)
            .title(TranslationManager.format(LANGUAGE, "mail.enable_2fa.title"))
            .paragraph(TranslationManager.format(LANGUAGE, "mail.enable_2fa.first_paragraph", USERNAME))
            .paragraph(TranslationManager.format(LANGUAGE, "mail.enable_2fa.second_paragraph", Directories.config().support_email))
            .toHtml();
        writeToFile("enable_2fa.html", ENABLE_2FA);

        final var ACCOUNT_SETTINGS_UPDATED = MailTemplate.create(LANGUAGE)
            .theme(THEME)
            .title(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.title"))
            .paragraph(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.first_paragraph"))
            .row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_username"), USERNAME)
            .row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_email"), EMAIL)
            .row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_language"), LANGUAGE.name())
            .row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_password"), "********")
            .paragraph(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.second_paragraph", Directories.config().support_email))
            .toHtml();
        writeToFile("account_settings_updated.html", ACCOUNT_SETTINGS_UPDATED);
    }

    private static String getUserDownloadsDir() {
        String userHome = System.getProperty("user.home");
        String downloadsDir = userHome + "/Downloads";
        return downloadsDir;
    }

    private static void writeToFile(String filename, String content) {
        final File file = new File(getUserDownloadsDir(), filename);
        try (var writer = new FileWriter(file)) {
            writer.write(content);
            Console.debug("Mail template written to: " + file.getAbsolutePath());
        } catch (java.io.IOException e) {
            Console.error("Failed to write to file: " + filename, e);
        }
    }
}
