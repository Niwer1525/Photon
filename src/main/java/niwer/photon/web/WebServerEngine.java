package niwer.photon.web;

import java.net.InetAddress;

import org.eclipse.jetty.server.ForwardedRequestCustomizer;
import org.slf4j.LoggerFactory;

import io.javalin.Javalin;
import io.javalin.plugin.bundled.RateLimitPlugin;
import niwer.lumen.Console;
import niwer.photon.Directories;
import niwer.photon.PhotonEngine;
import niwer.photon.util.PhotonLogTypes;
import niwer.photon.web.endpoints.ContactEndpoint;
import niwer.photon.web.endpoints.HomeEndpoint;
import niwer.photon.web.endpoints.IEndpoint;
import niwer.photon.web.endpoints.LicenseValidateEndpoint;
import niwer.photon.web.endpoints.LogoEndpoint;
import niwer.photon.web.endpoints.StatisticsEndpoint;
import niwer.photon.web.endpoints.StripePricesEndpoint;
import niwer.photon.web.endpoints.accounts.AccountEntitlementsEndpoint;
import niwer.photon.web.endpoints.accounts.AuthAccountEndpoint;
import niwer.photon.web.endpoints.accounts.CreateAccountEndpoint;
import niwer.photon.web.endpoints.accounts.DeleteAccountEndpoint;
import niwer.photon.web.endpoints.accounts.ExportAccountDataEndpoint;
import niwer.photon.web.endpoints.accounts.LogoutEndpoint;
import niwer.photon.web.endpoints.accounts.MeEndpoint;
import niwer.photon.web.endpoints.accounts.RefreshSessionEndpoint;
import niwer.photon.web.endpoints.accounts.UpdateAccountSettingsEndpoint;
import niwer.photon.web.endpoints.accounts.licenses.AccountLicenseCreateEndpoint;
import niwer.photon.web.endpoints.accounts.licenses.AccountLicenseListEndpoint;
import niwer.photon.web.endpoints.accounts.licenses.AccountLicenseProductsEndpoint;
import niwer.photon.web.endpoints.accounts.licenses.AccountLicenseRevokeEndpoint;
import niwer.photon.web.endpoints.accounts.totp.AuthAccount2FAEndpoint;
import niwer.photon.web.endpoints.accounts.totp.Confirm2FAEndpoint;
import niwer.photon.web.endpoints.accounts.totp.Disable2FAEndpoint;
import niwer.photon.web.endpoints.accounts.totp.Setup2FAEndpoint;
import niwer.photon.web.endpoints.admin.AdminBlogTopicsEndpoint;
import niwer.photon.web.endpoints.admin.AdminCreatePostEndpoint;
import niwer.photon.web.endpoints.admin.AdminDeleteBlogTopicEndpoint;
import niwer.photon.web.endpoints.admin.AdminDeletePostEndpoint;
import niwer.photon.web.endpoints.admin.AdminPostEndpoint;
import niwer.photon.web.endpoints.admin.AdminPostsEndpoint;
import niwer.photon.web.endpoints.admin.AdminSaveBlogTopicEndpoint;
import niwer.photon.web.endpoints.admin.AdminSqlEndpoint;
import niwer.photon.web.endpoints.admin.AdminTableDataEndpoint;
import niwer.photon.web.endpoints.admin.AdminTablesEndpoint;
import niwer.photon.web.endpoints.admin.AdminUpdatePostEndpoint;
import niwer.photon.web.endpoints.blog.BlogPostReactionEndpoint;
import niwer.photon.web.endpoints.blog.BlogTopicsEndpoint;
import niwer.photon.web.endpoints.blog.PostEndpoint;
import niwer.photon.web.endpoints.blog.PostsEndpoint;
import niwer.photon.web.endpoints.blog.PostsRssEndpoint;
import niwer.photon.web.endpoints.game.AddAntiCheatReportEndpoint;
import niwer.photon.web.endpoints.game.AddCrashReportEndpoint;
import niwer.photon.web.endpoints.game.AddHWIDEndpoint;
import niwer.photon.web.endpoints.game.InfoEndpoint;
import niwer.photon.web.endpoints.servers.AddServerEndpoint;
import niwer.photon.web.endpoints.servers.ServerListEndpoint;
import niwer.photon.web.endpoints.servers.StatusServersEndpoint;
import niwer.photon.web.endpoints.stripe.StripePurchaseSessionEndpoint;
import niwer.photon.web.endpoints.stripe.StripeWebhookEndpoint;
import niwer.photon.web.endpoints.updates.DownloadEndpoint;
import niwer.photon.web.endpoints.updates.GetAssetsEndpoint;
import niwer.photon.web.endpoints.updates.GetProductLatestVersionEndpoint;

public class WebServerEngine {

    public static void load() {
        Thread thread = new Thread(() -> {
            /* Change debug level */
            {
                PhotonLogTypes.silenceLogsFor("io.javalin");
                PhotonLogTypes.silenceLogsFor("org.eclipse.jetty");
            }

            /* Create the web server */
            final var WEB_SERVER = Javalin.create(cfg -> {
                cfg.startup.showJavalinBanner = false;
                System.out.println("SLF4J Provider: " + LoggerFactory.getILoggerFactory().getClass().getName());

                /* Register plugins */
                cfg.registerPlugin(new RateLimitPlugin(plugin_cfg -> {
                    plugin_cfg.setKeyFunction(ctx -> ctx.ip() + "-" + ctx.path()); // Use IP and path as the key for
                                                                                   // rate limiting
                }));
                cfg.bundledPlugins.enableCors(cors -> {
                    cors.addRule(it -> {
                        it.allowHost("http://localhost:3000", "https://niwer.dev", "https://www.niwer.dev");
                        it.allowCredentials = true;
                        it.exposeHeader("X-Photon-User-Token");
                    });
                });
                cfg.contextResolver.ip = ctx -> {
                    final String REMOTE = ctx.req().getRemoteAddr();
                    final String CF_IP = ctx.header("CF-Connecting-IP"); // Cloudflare header for the original client IP

                    boolean fromTunnel = false;
                    try {
                        fromTunnel = InetAddress.getByName(REMOTE).isLoopbackAddress(); // Check if the request is coming from a loopback address (e.g., Cloudflare tunnel)
                    } catch (java.net.UnknownHostException ignored) {}

                    return fromTunnel && CF_IP != null ? CF_IP : REMOTE; // Fallback to the remote address if the header is not present
                };

                /* Endpoints */
                IEndpoint.register(cfg, HomeEndpoint.class);
                IEndpoint.register(cfg, LogoEndpoint.class);
                IEndpoint.register(cfg, StatusServersEndpoint.class);
                IEndpoint.register(cfg, InfoEndpoint.class);
                IEndpoint.register(cfg, AddCrashReportEndpoint.class);
                IEndpoint.register(cfg, AddAntiCheatReportEndpoint.class);
                IEndpoint.register(cfg, AddHWIDEndpoint.class);
                IEndpoint.register(cfg, LicenseValidateEndpoint.class);
                IEndpoint.register(cfg, DownloadEndpoint.class);
                IEndpoint.register(cfg, GetAssetsEndpoint.class);
                IEndpoint.register(cfg, GetProductLatestVersionEndpoint.class);
                IEndpoint.register(cfg, StatisticsEndpoint.class);
                {
                    /* E-Mail */
                    IEndpoint.register(cfg, ContactEndpoint.class);
                }
                {
                    /* 2FA */
                    IEndpoint.register(cfg, Setup2FAEndpoint.class);
                    IEndpoint.register(cfg, Confirm2FAEndpoint.class);
                    IEndpoint.register(cfg, AuthAccount2FAEndpoint.class);
                    IEndpoint.register(cfg, Disable2FAEndpoint.class);
                }
                {
                    /* Admin panel */
                    IEndpoint.register(cfg, AdminTablesEndpoint.class);
                    IEndpoint.register(cfg, AdminTableDataEndpoint.class);
                    IEndpoint.register(cfg, AdminSqlEndpoint.class);

                    IEndpoint.register(cfg, AdminPostsEndpoint.class);
                    IEndpoint.register(cfg, AdminCreatePostEndpoint.class);
                    IEndpoint.register(cfg, AdminDeletePostEndpoint.class);
                    IEndpoint.register(cfg, AdminUpdatePostEndpoint.class);
                    IEndpoint.register(cfg, AdminPostEndpoint.class);
                    IEndpoint.register(cfg, AdminBlogTopicsEndpoint.class);
                    IEndpoint.register(cfg, AdminSaveBlogTopicEndpoint.class);
                    IEndpoint.register(cfg, AdminDeleteBlogTopicEndpoint.class);
                }
                {
                    /* Stripe */
                    IEndpoint.register(cfg, StripePricesEndpoint.class);
                    IEndpoint.register(cfg, StripePurchaseSessionEndpoint.class);
                    IEndpoint.register(cfg, StripeWebhookEndpoint.class);
                }
                {
                    /* Accounts */
                    IEndpoint.register(cfg, CreateAccountEndpoint.class);
                    IEndpoint.register(cfg, LogoutEndpoint.class);
                    IEndpoint.register(cfg, AuthAccountEndpoint.class);
                    IEndpoint.register(cfg, RefreshSessionEndpoint.class);
                    IEndpoint.register(cfg, AccountEntitlementsEndpoint.class);
                    IEndpoint.register(cfg, MeEndpoint.class);
                    IEndpoint.register(cfg, DeleteAccountEndpoint.class);
                    IEndpoint.register(cfg, ExportAccountDataEndpoint.class);
                    IEndpoint.register(cfg, UpdateAccountSettingsEndpoint.class);

                    IEndpoint.register(cfg, AccountLicenseListEndpoint.class);
                    IEndpoint.register(cfg, AccountLicenseProductsEndpoint.class);
                    IEndpoint.register(cfg, AccountLicenseCreateEndpoint.class);
                    IEndpoint.register(cfg, AccountLicenseRevokeEndpoint.class);
                }
                {
                    /* Servers */
                    IEndpoint.register(cfg, AddServerEndpoint.class);
                    IEndpoint.register(cfg, ServerListEndpoint.class);
                }
                {
                    /* Blog */
                    IEndpoint.register(cfg, PostsEndpoint.class);
                    IEndpoint.register(cfg, PostsRssEndpoint.class);
                    IEndpoint.register(cfg, PostEndpoint.class);
                    IEndpoint.register(cfg, BlogPostReactionEndpoint.class);
                    IEndpoint.register(cfg, BlogTopicsEndpoint.class);
                }

                /* Force Configure Jetty */
                cfg.jetty.host = Directories.config().webserver_host;
                cfg.jetty.port = Directories.config().webserver_port;
                cfg.jetty.modifyHttpConfiguration(httpConfig -> httpConfig.addCustomizer(new ForwardedRequestCustomizer()));
            });

            /* Start the web server */
            WEB_SERVER.start(Directories.config().webserver_host, Directories.config().webserver_port);

            Console.log(getServingBox(Directories.config().webserver_port)).container(PhotonEngine.LOGGER)
                    .type(PhotonLogTypes.WEB_SERVER).send();
        }, "Web Server Thread");
        thread.start();
    }

    /**
     * Get a printable serving box, so we can easily find where the web server is
     * hosted
     * 
     * @param port The port of the web server
     * @return The printable box as String
     */
    private static String getServingBox(int port) {
        final StringBuilder BUILDER = new StringBuilder();

        /* Prepare the box content */
        final String PADDING = "    ";
        final String LINE_1 = PADDING + "Serving!";
        final String LINE_2 = PADDING + String.format("- Local:    http://localhost:%d", port);
        final String LINE_3 = PADDING + String.format("- Network:  %s:%d", "http://"+PhotonEngine.getCurrentLocalIP(), port);

        /* Find the longest line to determine the box width */
        /* '3' is a little extra to the right side */
        int maxWidth = getLineMaxWidth(LINE_1, LINE_2, LINE_3) + 3;

        /* Print the box */
        BUILDER.append("\n"); // Default go to next line because Lumen will add text like [Class:233]
        BUILDER.append("┌" + "─".repeat(maxWidth) + "┐\n");
        BUILDER.append(addBordersToLine(LINE_1, maxWidth)).append("\n");
        BUILDER.append(addBordersToLine(LINE_2, maxWidth)).append("\n");
        BUILDER.append(addBordersToLine(LINE_3, maxWidth)).append("\n");
        BUILDER.append("└" + "─".repeat(maxWidth) + "┘");
        return BUILDER.toString();
    }

    /**
     * Pads the right side of the string with spaces up to the required width
     */
    private static String addBordersToLine(String line, int width) {
        return "│" + String.format("%-" + width + "s", line) + "│";
    }

    private static int getLineMaxWidth(String... lines) {
        int width = 1;

        /* Check for each line if it's longer or not, if longer then update 'width' */
        for (final String LINE : lines) {
            final int LENGTH = LINE.length();
            if (LENGTH > width) width = LENGTH;
        }

        return width;
    }
}
