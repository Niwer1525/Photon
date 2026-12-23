package niwer.photon.web.endpoints.accounts;

import java.util.concurrent.TimeUnit;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.Directories;
import niwer.photon.objects.ObjectUserAccount;
import niwer.photon.sql.PlayerAccountTable;
import niwer.photon.util.GsonUtils;
import niwer.photon.util.HashUtils;
import niwer.photon.util.TotpManager;
import niwer.photon.util.TranslationManager;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.util.email.Mail;
import niwer.photon.util.email.MailTemplate;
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

        final ProfileUpdateRequest request;
        try {
            request = GsonUtils.GSON.fromJson(handler.body(), ProfileUpdateRequest.class);
        } catch (Exception exception) {
            handler.status(HttpStatus.BAD_REQUEST).result("Invalid profile payload");
            return;
        }

        if (request == null || request.uuid == null || request.currentPassword == null) {
            handler.status(HttpStatus.BAD_REQUEST).result("Missing parameters");
            return;
        }

        if (request.uuid.isBlank() || request.currentPassword.isBlank()) {
            handler.status(HttpStatus.BAD_REQUEST).result("Parameters cannot be blank");
            return;
        }

        final ObjectUserAccount account = PlayerAccountTable.getAccountByUUID(request.uuid);
        if (account == null) {
            handler.status(HttpStatus.NOT_FOUND).result("Account not found");
            return;
        }

        /* Enforce 2FA check if enabled */
        if (account.isTotpEnabled()) {
            if (request.code == null || request.code.isBlank()) {
                handler.status(HttpStatus.BAD_REQUEST).result("Two-factor authentication code is required");
                return;
            }

            if (!TotpManager.verifyCodeWithRecovery(account.getTotpSecret(), request.code.trim(), account.getUuid())) {
                handler.status(HttpStatus.UNAUTHORIZED).result("Invalid 2FA code");
                return;
            }
        }

        if (!HashUtils.passwordMatches(account.password(), request.currentPassword)) {
            handler.status(HttpStatus.UNAUTHORIZED).result("Incorrect password");
            return;
        }

        final String nextUsername = request.username != null ? request.username.trim() : account.getUsername();
        final String nextEmail = request.email != null ? request.email.trim().toLowerCase() : account.getEmail();
        final String nextPassword = request.newPassword != null ? request.newPassword : null;

        if (nextUsername.isBlank() || nextEmail.isBlank()) {
            handler.status(HttpStatus.BAD_REQUEST).result("Username and email cannot be blank");
            return;
        }

        /* Create the mail template, we'll update it with the changes */
        final Language LANGUAGE = account.getLanguage();
        final MailTemplate TEMPLATE = MailTemplate.create(LANGUAGE)
            .title(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.title"))
            .paragraph(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.first_paragraph"))
            .paragraph(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.second_paragraph", Directories.config().support_email));

        if (!nextUsername.equalsIgnoreCase(account.getUsername())) {
            final ObjectUserAccount existingUsername = PlayerAccountTable.getAccountByUsername(nextUsername);
            if (existingUsername != null && !existingUsername.getUuid().equals(account.getUuid())) {
                handler.status(HttpStatus.BAD_REQUEST).result("An account with this username already exists.");
                return;
            }
            PlayerAccountTable.setUsername(account.getUuid(), nextUsername);
            TEMPLATE.row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_username"), nextUsername);
        }

        if (!nextEmail.equalsIgnoreCase(account.getEmail())) {
            final ObjectUserAccount existingEmail = PlayerAccountTable.getAccountByEmail(nextEmail);
            if (existingEmail != null && !existingEmail.getUuid().equals(account.getUuid())) {
                handler.status(HttpStatus.BAD_REQUEST).result("An account with this email already exists.");
                return;
            }
            PlayerAccountTable.setEmail(account.getUuid(), nextEmail);
            TEMPLATE.row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_email"), nextEmail);
        }

        if (nextPassword != null && !nextPassword.isBlank()) {
            if (nextPassword.length() < 8) {
                handler.status(HttpStatus.BAD_REQUEST).result("Password must be at least 8 characters long");
                return;
            }
            if (request.confirmNewPassword == null || !nextPassword.equals(request.confirmNewPassword)) {
                handler.status(HttpStatus.BAD_REQUEST).result("New passwords do not match");
                return;
            }
            PlayerAccountTable.setPassword(account.getUuid(), nextPassword);
            TEMPLATE.row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_password"), "*".repeat(nextPassword.length()));
        }

        // .row(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.type.new_language"), LANGUAGE.name()) //TODO Add language change support if needed
                
        /* Send the mail */
        Mail.subject(TranslationManager.format(LANGUAGE, "mail.account_settings_updated.subject"))
            .to(account.getEmail())
            .template(TEMPLATE)
            .send(); // No need to wait for the future, just fire and forget

        final ObjectUserAccount updatedAccount = PlayerAccountTable.getAccountByUUID(account.getUuid());
        handler.json(updatedAccount == null ? account.payload() : updatedAccount.payload());
    }

    private record ProfileUpdateRequest(
        String uuid,
        String currentPassword,
        String username,
        String email,
        String newPassword,
        String confirmNewPassword,
        String code
    ) {}
}
