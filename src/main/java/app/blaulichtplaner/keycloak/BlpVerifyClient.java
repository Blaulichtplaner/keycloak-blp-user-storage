package app.blaulichtplaner.keycloak;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;

import org.jboss.logging.Logger;
import org.keycloak.util.JsonSerialization;

/**
 * Calls the Blaulichtplaner verify endpoint (Cloud Function externalAuth-verify)
 * to check the email and the external password of a user.
 */
public class BlpVerifyClient {

    private static final Logger LOG = Logger.getLogger(BlpVerifyClient.class);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient httpClient;
    private final String verifyUrl;
    private final String clientId;
    private final String clientSecret;

    public BlpVerifyClient(HttpClient httpClient, String verifyUrl, String clientId, String clientSecret) {
        this.httpClient = httpClient;
        this.verifyUrl = verifyUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    /**
     * @return the verified user data or empty if the credentials are invalid
     *         or the endpoint is not reachable
     */
    public Optional<VerifiedUser> verify(String email, String password) {
        Optional<VerifiedUser> result = Optional.empty();
        try {
            String body = JsonSerialization.writeValueAsString(Map.of("email", email, "password", password));
            HttpRequest request = HttpRequest.newBuilder(URI.create(verifyUrl))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .header("Authorization", basicAuth())
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                result = Optional.of(VerifiedUser.fromMap(JsonSerialization.readValue(response.body(), Map.class)));
            } else if (response.statusCode() != 401) {
                LOG.warnf("Blaulichtplaner verify returned status %d: %s", response.statusCode(), response.body());
            }
        } catch (IOException e) {
            LOG.warn("Blaulichtplaner verify request failed", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.warn("Blaulichtplaner verify request interrupted", e);
        }
        return result;
    }

    private String basicAuth() {
        String credentials = clientId + ":" + clientSecret;
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    public record VerifiedUser(String uid, String email, String firstName, String lastName,
                               String companyId, String companyLabel) {

        static VerifiedUser fromMap(Map<?, ?> data) {
            return new VerifiedUser(string(data, "uid"), string(data, "email"), string(data, "firstName"),
                    string(data, "lastName"), string(data, "companyId"), string(data, "companyLabel"));
        }

        private static String string(Map<?, ?> data, String key) {
            Object value = data.get(key);
            return value == null ? null : value.toString();
        }
    }
}
