package niwer.photon.web.endpoints;

import java.util.concurrent.TimeUnit;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.Directories;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.util.email.Mail;
import niwer.photon.util.email.MailUtils;
import niwer.photon.web.HttpMethod;

/**
 * This class represents the endpoint for handling contact form submissions.
 * It processes incoming requests, extracts relevant information, and sends contact messages via email using the MailManager.
 */
public class ContactEndpoint implements IEndpoint {

    @Override public String path() { return "/email/contact"; }

    @Override public HttpMethod method() { return HttpMethod.POST; }

    @Override public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 5, TimeUnit.HOURS); // Limit to 5 requests per hour per IP address

        try {
            String senderName = handler.formParam("name");
            if(senderName == null) senderName = "Anonymous"; // Default to "Anonymous" if the sender's name is not provided

            /* Validate the visitor's email address by checking its syntax. */
            final String VISITOR_EMAIL = handler.formParam("email");
            if(VISITOR_EMAIL == null || VISITOR_EMAIL.isBlank()) {
                handler.status(HttpStatus.BAD_REQUEST).result("Visitor email cannot be null or blank.");
                return;
            }
            if(!MailUtils.isValidEmailSyntax(VISITOR_EMAIL)) {
                handler.status(HttpStatus.BAD_REQUEST).result("Invalid email format.");
                return;
            }

            final String MESSAGE = handler.formParam("message");
            if(MESSAGE == null || MESSAGE.isBlank()) {
                handler.status(HttpStatus.BAD_REQUEST).result("Message body cannot be null or blank.");
                return;
            }

            final Language LANGUAGE = Language.fromString(handler.formParam("lang"));
            if(LANGUAGE == null) {
                handler.status(HttpStatus.BAD_REQUEST).result("Invalid language parameter.");
                return;
            }
            
            /* Prepare the mail */
            final Mail MAIL = Mail.create("Contact Form Submission | " + senderName + " - " + VISITOR_EMAIL)
                .to(Directories.config().support_email)
                .replyTo(senderName, VISITOR_EMAIL)
                .cc(VISITOR_EMAIL) // CC the visitor to confirm receipt of their message
                .text(MESSAGE);

            /* Attach files to the mail */
            final var ATTACHMENTS = handler.uploadedFiles("attachment");
            for(final var ATTACHMENT : ATTACHMENTS) {
                if(ATTACHMENT == null || ATTACHMENT.contentType() == null || ATTACHMENT.filename() == null) continue; // Skip invalid files
                if(ATTACHMENT.contentType().isBlank() || ATTACHMENT.filename().isBlank()) continue; // Skip files with blank content type or filename
                if(ATTACHMENT.content() == null) continue; // Skip files with no content

                MAIL.attach(ATTACHMENT.filename(), ATTACHMENT.content().readAllBytes(), ATTACHMENT.contentType());
            }

            /* Send the mail */
            handler.future(() -> 
                MAIL.send()
                    .thenRun(() -> handler.status(HttpStatus.OK).result("Message sent successfully."))
                    .exceptionally(ex -> {
                        handler.status(HttpStatus.INTERNAL_SERVER_ERROR).result("Failed to send message: " + ex.getMessage());
                        return null;
                    })
            );
        } catch (Exception e) {
            IEndpoint.handleException(ContactEndpoint.class, handler, e);
        }
    }
}