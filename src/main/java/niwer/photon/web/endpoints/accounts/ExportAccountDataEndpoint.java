package niwer.photon.web.endpoints.accounts;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.PhotonEngine;
import niwer.photon.objects.ObjectUserAccount;
import niwer.photon.sql.AnticheatTable;
import niwer.photon.sql.CrashReportTable;
import niwer.photon.sql.DiscordLogTable;
import niwer.photon.sql.HWIDTable;
import niwer.photon.sql.LicenseTable;
import niwer.photon.sql.PlayerAccountTable;
import niwer.photon.sql.store.PurchaseTable;
import niwer.photon.sql.store.SubscriptionTable;
import niwer.photon.util.GsonUtils;
import niwer.photon.util.HashUtils;
import niwer.photon.util.TotpManager;
import niwer.photon.util.session.SessionManager;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.IEndpoint;
import niwer.queryon.queries.Expressions;
import niwer.queryon.queries.interaction.SelectionManager;
import niwer.queryon.queries.interaction.SelectionManager.EnumOrder;

public class ExportAccountDataEndpoint implements IEndpoint {

    @Override public String path() { return "/accounts/export_data"; }

    @Override public HttpMethod method() { return HttpMethod.POST; }

    @Override
    public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 3, TimeUnit.MINUTES);

        try {
            /* Validate the request and the user's session */
            final ObjectUserAccount SESSION_ACCOUNT = SessionManager.requireAccount(handler);
            if (SESSION_ACCOUNT == null) return;

            final ExportRequest REQUEST;
            try {
                REQUEST = handler.bodyAsClass(ExportRequest.class);
            } catch (Exception e) {
                handler.status(HttpStatus.BAD_REQUEST).result("Invalid export request");
                return;
            }
            if (REQUEST == null || REQUEST.password() == null || REQUEST.password().isBlank()) {
                handler.status(HttpStatus.BAD_REQUEST).result("Password is required");
                return;
            }

            /* Get the user's account */
            final ObjectUserAccount ACCOUNT = PlayerAccountTable.getAccountByUUID(SESSION_ACCOUNT.getUuid());
            if (ACCOUNT == null || ACCOUNT.password() == null || !HashUtils.passwordMatches(ACCOUNT.password(), REQUEST.password())) {
                handler.status(HttpStatus.UNAUTHORIZED).result("Invalid password");
                return;
            }

            /* If the user has two-factor authentication enabled, verify the code */
            if (ACCOUNT.isTotpEnabled()) {
                if (REQUEST.code() == null || REQUEST.code().isBlank()) {
                    handler.status(HttpStatus.BAD_REQUEST).result("Two-factor authentication code is required");
                    return;
                }
                if (!TotpManager.verifyCodeWithRecovery(ACCOUNT.getTotpSecret(), REQUEST.code().trim(), ACCOUNT.getUuid())) {
                    handler.status(HttpStatus.UNAUTHORIZED).result("Invalid two-factor authentication code");
                    return;
                }
            }
            
            /* Create the export archive */
            final byte[] ZIP_BYTES = createExportArchive(ACCOUNT);
            handler.status(HttpStatus.OK)
                .contentType("application/zip")
                .header("Content-Disposition", "attachment; filename=\"photon-account-data.zip\"")
                .header("Cache-Control", "no-store, private")
                .header("Pragma", "no-cache")
                .header("X-Content-Type-Options", "nosniff")
                .result(new ByteArrayInputStream(ZIP_BYTES));
        } catch (Exception e) {
            IEndpoint.handleException(ExportAccountDataEndpoint.class, handler, e);
        }
    }

    //TODO: Maybe I should make this whole code more modular and easier to test, but for now this is fine. I don't want to over-engineer it.
    private static byte[] createExportArchive(ObjectUserAccount account) throws Exception {
        final String UUID = account.getUuid();
        final String EMAIL = account.getEmail();
        final Map<String, Object> EXPORT = new LinkedHashMap<>();

        EXPORT.put("account.json", accountData(account));
        EXPORT.put("purchases.json", SelectionManager.select(PhotonEngine.DATA_BASE, PurchaseTable.class,
                "customer_email", "customer_name", "product_id", "stripe_customer_id", "status",
                "linked_account_uuid", "created_at", "updated_at", "redeemed_at", "github_username")
            .where(Expressions.or(
                Expressions.isEqualTo("linked_account_uuid", UUID),
                Expressions.isEqualTo("LOWER(customer_email)", EMAIL.toLowerCase(Locale.ROOT))
            ))
            .executeMap());
        EXPORT.put("subscriptions.json", SelectionManager.select(PhotonEngine.DATA_BASE, SubscriptionTable.class,
                "customer_email", "account_uuid", "customer_name", "product_id", "customer_id",
                "subscription_id", "status", "expires_at", "updated_at")
            .where(Expressions.or(
                Expressions.isEqualTo("account_uuid", UUID),
                Expressions.isEqualTo("LOWER(customer_email)", EMAIL.toLowerCase(Locale.ROOT))
            ))
            .executeMap());
        EXPORT.put("licenses.json", SelectionManager.select(PhotonEngine.DATA_BASE, LicenseTable.class,
                "license_key", "product_id", "name", "customer_email", "hwid", "status",
                "created_at", "activated_at", "expires_at")
            .where(Expressions.isEqualTo("LOWER(customer_email)", EMAIL.toLowerCase(Locale.ROOT)))
            .executeMap());
        EXPORT.put("licenses-issued.json", SelectionManager.select(PhotonEngine.DATA_BASE, LicenseTable.class,
                "product_id", "status", "created_at", "activated_at", "expires_at")
            .where(Expressions.and(
                Expressions.isEqualTo("creator_uuid", UUID),
                Expressions.or(
                    Expressions.isNull("customer_email"),
                    Expressions.isNotEqualTo("LOWER(customer_email)", EMAIL.toLowerCase(Locale.ROOT))
                )
            ))
            .executeMap());
        EXPORT.put("hardware.json", SelectionManager.select(PhotonEngine.DATA_BASE, HWIDTable.class,
                "userHWID", "operatingSystem")
            .where(Expressions.isEqualTo("userUUID", UUID))
            .executeMap());
        EXPORT.put("crash-reports.json", SelectionManager.select(PhotonEngine.DATA_BASE, CrashReportTable.class,
                "fileName", "fileMessage", "side", "timestamp")
            .where(Expressions.isEqualTo("userUUID", UUID))
            .orderBy("timestamp", EnumOrder.ASC)
            .executeMap());
        EXPORT.put("anti-cheat-reports.json", SelectionManager.select(PhotonEngine.DATA_BASE, AnticheatTable.class,
                "fileName", "fileMessage", "operatingSystem", "timestamp")
            .where(Expressions.isEqualTo("userUUID", UUID))
            .orderBy("timestamp", EnumOrder.ASC)
            .executeMap());

        if (account.getDiscordID() == null || account.getDiscordID().isBlank()) EXPORT.put("discord-moderation.json", List.of());
        else {
            EXPORT.put("discord-moderation.json", SelectionManager.select(PhotonEngine.DATA_BASE, DiscordLogTable.class,
                    "guild_id", "discord_user_id", "moderation_type", "reason", "duration_seconds", "timestamp")
                .where(Expressions.isEqualTo("discord_user_id", account.getDiscordID()))
                .orderBy("timestamp", EnumOrder.ASC)
                .executeMap().stream()
                .map(row -> {
                    final Map<String, Object> REDACTED_ROW = new LinkedHashMap<>(row);
                    REDACTED_ROW.put("moderator_discord_id", "[redacted]");
                    return REDACTED_ROW;
                })
                .toList());
        }

        EXPORT.put("export-info.json", Map.of(
            "generated_at", Instant.now().toString(),
            "excluded", List.of(
                "password hash",
                "TOTP secret",
                "recovery-code hashes",
                "session and refresh tokens",
                "Discord authorization code",
                "purchase and checkout redemption references"
            ),
            "redacted", List.of("moderator Discord IDs; customer details and license keys for licenses issued to other accounts"),
            "not_linked", List.of("anonymous blog views and reactions cannot be associated with an account")
        ));

        return createZip(EXPORT);
    }

    static byte[] createZip(Map<String, Object> files) throws IOException {
        try (ByteArrayOutputStream OUTPUT = new ByteArrayOutputStream();
             ZipOutputStream ZIP = new ZipOutputStream(OUTPUT)) {
            for (Map.Entry<String, Object> FILE : files.entrySet()) {
                ZIP.putNextEntry(new ZipEntry(FILE.getKey()));
                ZIP.write(GsonUtils.GSON.toJson(FILE.getValue()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                ZIP.closeEntry();
            }
            ZIP.finish();
            return OUTPUT.toByteArray();
        }
    }

    private static Map<String, Object> accountData(ObjectUserAccount account) {
        final Map<String, Object> DATA = new LinkedHashMap<>();
        DATA.put("username", account.getUsername());
        DATA.put("email", account.getEmail());
        DATA.put("uuid", account.getUuid());
        DATA.put("discord_id", account.getDiscordID());
        DATA.put("administrator", account.isAdministrator());
        DATA.put("language", account.getLanguage().name());
        DATA.put("two_factor_enabled", account.isTotpEnabled());
        DATA.put("deletion_status", account.getDeletionStatus().name());
        DATA.put("deleted_at", account.getDeletedAt());
        return DATA;
    }

    private record ExportRequest(String password, String code) {}
}
