package niwer.photon.web.endpoints.accounts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipInputStream;

import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

class ExportAccountDataEndpointTest {

    @Test
    void createsZipEntriesContainingJson() throws Exception {
        final Map<String, Object> FILES = new LinkedHashMap<>();
        FILES.put("account.json", Map.of("username", "test-user"));
        FILES.put("purchases.json", java.util.List.of());
        final byte[] ARCHIVE = ExportAccountDataEndpoint.createZip(FILES);

        try (ZipInputStream ZIP = new ZipInputStream(new ByteArrayInputStream(ARCHIVE))) {
            assertEquals("account.json", ZIP.getNextEntry().getName());
            final String ACCOUNT_JSON = new String(ZIP.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals("test-user", JsonParser.parseString(ACCOUNT_JSON).getAsJsonObject().get("username").getAsString());
            assertEquals("purchases.json", ZIP.getNextEntry().getName());
            assertEquals(0, JsonParser.parseString(new String(ZIP.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonArray().size());
        }
    }
}
