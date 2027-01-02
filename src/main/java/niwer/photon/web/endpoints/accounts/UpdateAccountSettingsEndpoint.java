package niwer.photon.web.endpoints.accounts;

import java.util.concurrent.TimeUnit;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.Directories;
import niwer.photon.objects.ObjectUserAccount;
import niwer.photon.sql.PlayerAccountTable;
import niwer.photon.util.HashUtils;
import niwer.photon.util.TotpManager;
import niwer.photon.util.TranslationManager;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.util.email.Mail;
import niwer.photon.util.email.MailTemplate;
import niwer.photon.util.session.SessionManager;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.IEndpoint;

/**
 * Endpoint to update a user's profile information, including username, email, and password.
 * 
 * @author Niwer
 */
public class UpdateAccountSettingsEndpoint implements IEndpoint {

    @Override public String path() { return "/accounts/update_profile"; }

    @Override public HttpMethod method() { return HttpMethod.POST; }

    @Override
    public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 5, TimeUnit.MINUTES);

        try {
            final ObjectUserAccount ACCOUNT = SessionManager.requireAccount(handler);
            if (ACCOUNT == null) return;

            /* Enforce 2FA check if enabled */
            if (ACCOUNT.isTotpEnabled()) {
                final String CODE = handler.formParam("code");
                if (CODE == null || CODE.isBlank()) {
                    handler.status(HttpStatus.BAD_REQUEST).result("Two-factor authentication code is required");
                    return;
                }
                if (!TotpManager.verifyCodeWithRecovery(ACCOUNT.getTotpSecret(), CODE.trim(), ACCOUNT.getUuid())) {
                    handler.status(HttpStatus.UNAUTHORIZED).result("Invalid 2FA code");
                    return;
                }
            }
    
            /* Validate the current password */
            final String CURRENT_PASSWORD = handler.formParam("currentPassword");
            if (!HashUtils.passwordMatches(ACCOUNT.password(), CURRENT_PASSWORD)) {
                handler.status(HttpStatus.UNAUTHORIZED).result("Incorrect password");
                return;
            }
            
            /* Validate email and username inputs */
            final String USERNAME = handler.formParam("username");
            final String EMAIL = handler.formParam("email");
            final String SANITIZED_USERNAME = USERNAME != null ? USERNAME.trim() : ACCOUNT.getUsername();
            final String SANITIZED_EMAIL = EMAIL != null ? EMAIL.trim().toLowerCase() : ACCOUNT.getEmail();
            if (SANITIZED_USERNAME.isBlank()) {
                handler.status(HttpStatus.BAD_REQUEST).result("Username cannot be blank");
                return;
            }
            if (SANITIZED_EMAIL.isBlank()) {
                handler.status(HttpStatus.BAD_REQUEST).result("Email cannot be blank");
                return;
            }
    
            /* Create the mail template, we'll update it with the changes */
            final Language LANGUAGE = ACCOUNT.getLanguage();
            final MailTemplate TEMPLATE = MailTemplate.create(LANGUAGE)
                .title(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.title"))
                .paragraph(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.first_paragraph"))
                .paragraph(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.second_paragraph", Directories.config().support_email));
    
            if (!SANITIZED_USERNAME.equalsIgnoreCase(ACCOUNT.getUsername())) {
                final ObjectUserAccount EXISTING_USERNAME = PlayerAccountTable.getAccountByUsername(SANITIZED_USERNAME);
                if (EXISTING_USERNAME != null && !EXISTING_USERNAME.getUuid().equals(ACCOUNT.getUuid())) {
                    handler.status(HttpStatus.BAD_REQUEST).result("An account with this username already exists.");
                    return;
                }
                PlayerAccountTable.setUsername(ACCOUNT.getUuid(), SANITIZED_USERNAME);
                TEMPLATE.row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_username"), SANITIZED_USERNAME);
            }
    
            if (!SANITIZED_EMAIL.equalsIgnoreCase(ACCOUNT.getEmail())) {
                final ObjectUserAccount EXISTING_EMAIL = PlayerAccountTable.getAccountByEmail(SANITIZED_EMAIL);
                if (EXISTING_EMAIL != null && !EXISTING_EMAIL.getUuid().equals(ACCOUNT.getUuid())) {
                    handler.status(HttpStatus.BAD_REQUEST).result("Unable to update your email adress."); // Avoid clearly stating that the email is already in use to prevent email enumeration attacks
                    return;
                }
                PlayerAccountTable.setEmail(ACCOUNT.getUuid(), SANITIZED_EMAIL);
                TEMPLATE.row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_email"), SANITIZED_EMAIL);
            }
    
            final String NEW_PASSWORD = handler.formParam("newPassword");
            if (NEW_PASSWORD != null && !NEW_PASSWORD.isBlank()) { // If the user wants to change their password
                if (NEW_PASSWORD.length() < 8) { // Enforce a minimum password length of 8 characters
                    handler.status(HttpStatus.BAD_REQUEST).result("Password must be at least 8 characters long");
                    return;
                }
                final String CONFIRM_NEW_PASSWORD = handler.formParam("confirmNewPassword");
                if (CONFIRM_NEW_PASSWORD == null || !NEW_PASSWORD.equals(CONFIRM_NEW_PASSWORD)) { // Ensure the new password and confirmation match
                    handler.status(HttpStatus.BAD_REQUEST).result("New passwords do not match");
                    return;
                }
                PlayerAccountTable.setPassword(ACCOUNT.getUuid(), NEW_PASSWORD);
                TEMPLATE.row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_password"), "*".repeat(NEW_PASSWORD.length()));
            }
            
            final String NEW_LANGUAGE = handler.formParam("lang");
            if (NEW_LANGUAGE != null && !NEW_LANGUAGE.isBlank()) {
                final Language LANGUAGE_ENUM = Language.fromString(NEW_LANGUAGE);
                if (LANGUAGE_ENUM == null) {
                    handler.status(HttpStatus.BAD_REQUEST).result("Invalid language");
                    return;
                }
                PlayerAccountTable.setLanguageFromUUID(ACCOUNT.getUuid(), LANGUAGE_ENUM);
                TEMPLATE.row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_language"), LANGUAGE_ENUM.name());
            }
                    
            /* Send the mail */
            Mail.create(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.subject"))
                .to(ACCOUNT.getEmail())
                .template(TEMPLATE)
                .send(); // No need to wait for the future, just fire and forget
    
            final ObjectUserAccount updatedAccount = PlayerAccountTable.getAccountByUUID(ACCOUNT.getUuid());
            handler.json(updatedAccount == null ? ACCOUNT.payload() : updatedAccount.payload());
        } catch (Exception e) {
            IEndpoint.handleException(UpdateAccountSettingsEndpoint.class, handler, e);
        }
    }
}
