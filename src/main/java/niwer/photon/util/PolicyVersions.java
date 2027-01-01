package niwer.photon.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.google.gson.JsonParser;

import niwer.photon.Directories;

public class PolicyVersions {
    private static final String TERMS_VERSIONS = "https://raw.githubusercontent.com/%s/Niwer1525/%s/terms_version.json";
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private static volatile Policy termsOfService;
    private static volatile Policy termsOfSale;
    private static volatile Policy privacyPolicy;

    public static void refresh() throws Exception {
        final String URL = String.format(TERMS_VERSIONS, Directories.config().github_username, "main"); // Use the configured GitHub username to fetch the terms version file and the main branch

        var request = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(10)).build();
        var response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("Manifest: HTTP " + response.statusCode());

        var json = JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonObject("terms_of_sale");
        termsOfSale = new Policy(json.get("version").getAsString(), json.get("sha256_english").getAsString(), json.get("sha256_french").getAsString());
    }

    /**
     * Represents a policy with its version and SHA256 hashes for English and French terms.
     * @param version The version of the policy. (Which is a date)
     * @param sha256_english
     * @param sha256_french
     */
    public record Policy(String version, String sha256_english, String sha256_french) {}

    /** 
     * @return The current terms of service policy, or null if it has not been loaded yet.
     */
    public static PolicyVersions.Policy termsOfService() { return termsOfService; }

    /**
     * @return The current terms of sale policy, or null if it has not been loaded yet.
     */
    public static Policy termsOfSale() { return termsOfSale; }

    /**
     * @return The current privacy policy, or null if it has not been loaded yet.
     */
    public static Policy privacyPolicy() { return privacyPolicy; }
}
