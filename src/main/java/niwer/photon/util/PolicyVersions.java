package niwer.photon.util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.google.gson.JsonParser;

public class PolicyVersions {
    private static final String TERMS_OF_SALE_URL = "https://raw.githubusercontent.com/niwer/Niwer1525/main/terms_version.json";

    public record Policy(String version, String sha256_english, String sha256_french) {}

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static volatile Policy termsOfSale;

    public static void refresh() throws Exception {
        var request = HttpRequest.newBuilder(URI.create(TERMS_OF_SALE_URL)).timeout(Duration.ofSeconds(10)).build();
        var response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("Manifest: HTTP " + response.statusCode());

        var json = JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonObject("terms_of_sale");
        termsOfSale = new Policy(json.get("version").getAsString(), json.get("sha256_english").getAsString(), json.get("sha256_french").getAsString());
    }

    public static Policy termsOfSale() { return termsOfSale; }
}
