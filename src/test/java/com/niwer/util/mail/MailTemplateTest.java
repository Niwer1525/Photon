package com.niwer.util.mail;

import java.io.File;
import java.io.FileWriter;

import niwer.lumen.Console;
import niwer.photon.Directories;
import niwer.photon.util.TranslationManager;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.util.email.MailTemplate;

public class MailTemplateTest {

    public static void main(String[] args) {
        TranslationManager.loadAllLanguages("lang");
        Directories.load();

        final String USERNAME = "JohnDoe";
        final String EMAIL = "john.doe@example.com";

        final var WELCOME = MailTemplate.create(Language.FRENCH)
            .title("Welcome!")
            .paragraph("Hello " + USERNAME + ",\n\nThank you for creating an account with us. We're excited to have you on board!")
            .row("Username", USERNAME)
            .row("Email", EMAIL)
            .paragraph("If you have any questions or need assistance, feel free to reach out at " + Directories.config().support_email + ".")
            .paragraph("Best regards,\nNiwer")
            .toHtml();
        writeToFile("welcome.html", WELCOME);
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
