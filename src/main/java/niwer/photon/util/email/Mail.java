package niwer.photon.util.email;

import java.util.concurrent.CompletableFuture;

import org.simplejavamail.api.email.EmailPopulatingBuilder;
import org.simplejavamail.api.mailer.Mailer;
import org.simplejavamail.api.mailer.config.TransportStrategy;
import org.simplejavamail.email.EmailBuilder;
import org.simplejavamail.mailer.MailerBuilder;
import org.simplejavamail.recipient.RecipientBuilder;

import jakarta.mail.Message.RecipientType;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import niwer.lumen.Console;
import niwer.photon.Directories;
import niwer.photon.PhotonEngine;
import niwer.photon.sql.MailTable;
import niwer.photon.util.PhotonLogTypes;

/**
 * Fluent wrapper around Simple Java Mail.
 *
 * <pre>
 * Mail.subject("Hello").to("a@b.com").text("Hi!").send();
 * </pre>
 */
public final class Mail {

    private static final String SENDER_NAME = "Niwer.dev";

    private static Mailer mailer; // Created on first use, never at class loading

    private final EmailPopulatingBuilder EMAIL;
    private final String SUBJECTG;
    
    private boolean hasRecipient;
    private boolean hasText;
    private boolean hasHtml;

    private Mail(String subject) {
        if(subject == null || subject.isBlank()) throw new IllegalArgumentException("Email subject cannot be null or blank.");
        if(!Directories.config().hasEmailConfig(Directories.config().no_reply_email)) {
            if(Directories.config().isDevEnvironment()) Console.debug("Mail configuration is not set. Emails will not be sent in dev environment.");
            else throw new IllegalArgumentException("Mail configuration is not set."); // We do this check only for non-dev environments, since in dev we don't want to require a valid email configuration.
        }

        final String SANATIZED_SUBJECT = subject.replaceAll("[\\r\\n]+", " "); // Prevent header injection

        this.SUBJECTG = SANATIZED_SUBJECT;
        this.EMAIL = EmailBuilder.startingBlank()
            .from(SENDER_NAME, Directories.config().no_reply_email) // We're using the no-reply email as the sender since this class is only used for sending automated emails, not for receiving replies.
            .withSubject(SANATIZED_SUBJECT);
    }

    public static Mail create(String subject) {
        return new Mail(subject);
    }

    public Mail to(String address) {
        EMAIL.withRecipients(new RecipientBuilder().withAddress(address).withType(RecipientType.TO).build());
        hasRecipient = true;
        return this;
    }

    public Mail cc(String address) {
        EMAIL.withRecipients(new RecipientBuilder().withAddress(address).withType(RecipientType.CC).build());
        hasRecipient = true;
        return this;
    }

    public Mail bcc(String address) {
        EMAIL.withRecipients(new RecipientBuilder().withAddress(address).withType(RecipientType.BCC).build());
        hasRecipient = true;
        return this;
    }

    public Mail replyTo(String name, String address) {
        EMAIL.withReplyTo(name, checked(address));
        return this;
    }

    public Mail text(String body) {
        EMAIL.withPlainText(requireBody(body));
        hasText = true;
        return this;
    }

    public Mail html(String body) {
        EMAIL.withHTMLText(requireBody(body));
        hasHtml = true;
        return this;
    }

    /**
     * Renders mail/{lang}/{name}.html inside mail/layout.html.
     */
    public Mail template(MailTemplate template) {
        if(template == null) throw new IllegalArgumentException("Mail template cannot be null.");
        return html(template.toHtml());
    }

    public Mail attach(String fileName, byte[] data, String mimeType) {
        EMAIL.withAttachment(fileName, data, mimeType);
        return this;
    }

    /**
     * Embeds an image, used in the HTML as {@code <img src="cid:contentId">}.
     */
    public Mail image(String contentId, byte[] data, String mimeType) {
        EMAIL.withEmbeddedImage(contentId, data, mimeType);
        return this;
    }

    /**
     * Sends asynchronously. Failures are logged, and also reported through the returned future.
     */
    public CompletableFuture<Void> send() {
        if(!hasRecipient) throw new IllegalStateException("Email has no recipient.");
        if(!hasText && !hasHtml) throw new IllegalStateException("Email has no body.");
        if(!Directories.config().hasSMTPConfig() && Directories.config().isDevEnvironment()) return CompletableFuture.completedFuture(null); // In dev env, if the SMTP isn't configured, we just skip sending the email. This is useful for local development where you don't want to send real emails.

        return mailer().sendMail(EMAIL.buildEmail()).whenComplete((ok, error) -> {
            if(error != null) Console.log("Failed to send email.", error).sendToProcessor().error().container(PhotonEngine.LOGGER).type(PhotonLogTypes.EMAIL).send();
            if(ok != null) {
                MailTable.saveMail(this.SUBJECTG);
                Console.log("Email sent successfully: %s", this.SUBJECTG).sendToProcessor().type(PhotonLogTypes.EMAIL).container(PhotonEngine.LOGGER).send();
            }
        });
    }

    private static synchronized Mailer mailer() {
        if(mailer != null) return mailer;
        if(!Directories.config().hasSMTPConfig()) throw new IllegalStateException("Mail server configuration is not set.");

        return mailer = MailerBuilder.withSMTPServer(
                Directories.config().mail_smtp_host,
                Directories.config().mail_smtp_port,
                Directories.config().mail_username,
                Directories.config().mail_password)
            .withTransportStrategy(TransportStrategy.SMTP_TLS)
            .async()
            .buildMailer();
    }

    private static String requireBody(String body) {
        if(body == null || body.isBlank()) throw new IllegalArgumentException("Email body cannot be null or blank.");
        return body;
    }

    /**
     * Accepts exactly one well-formed address.
     */
    private static String checked(String address) {
        if(address == null || address.isBlank()) throw new IllegalArgumentException("Email address cannot be null or blank.");
        try {
            new InternetAddress(address, true).validate();
            return address;
        } catch (AddressException e) {
            throw new IllegalArgumentException("Invalid email address.", e);
        }
    }
}