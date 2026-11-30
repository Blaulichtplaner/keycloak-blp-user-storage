package app.blaulichtplaner.keycloak;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

import org.keycloak.component.ComponentModel;
import org.keycloak.component.ComponentValidationException;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.provider.ProviderConfigurationBuilder;
import org.keycloak.storage.UserStorageProviderFactory;

public class BlpUserStorageProviderFactory implements UserStorageProviderFactory<BlpUserStorageProvider> {

    public static final String PROVIDER_ID = "blaulichtplaner";
    static final String CONFIG_VERIFY_URL = "verifyUrl";
    static final String CONFIG_CLIENT_ID = "clientId";
    static final String CONFIG_CLIENT_SECRET = "clientSecret";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Override
    public BlpUserStorageProvider create(KeycloakSession session, ComponentModel model) {
        BlpVerifyClient verifyClient = new BlpVerifyClient(httpClient, model.get(CONFIG_VERIFY_URL),
                model.get(CONFIG_CLIENT_ID), model.get(CONFIG_CLIENT_SECRET));
        return new BlpUserStorageProvider(session, model, verifyClient);
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    @Override
    public String getHelpText() {
        return "Anmeldung mit E-Mail und externem Passwort aus dem Blaulichtplaner";
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return ProviderConfigurationBuilder.create()
                .property().name(CONFIG_VERIFY_URL).label("Verify URL")
                .helpText("URL der Blaulichtplaner Function externalAuth-verify")
                .type(ProviderConfigProperty.STRING_TYPE).required(true).add()
                .property().name(CONFIG_CLIENT_ID).label("Client ID")
                .helpText("Client ID der Firma im Blaulichtplaner")
                .type(ProviderConfigProperty.STRING_TYPE).required(true).add()
                .property().name(CONFIG_CLIENT_SECRET).label("Client Secret")
                .helpText("Client Secret der Firma im Blaulichtplaner")
                .type(ProviderConfigProperty.PASSWORD).secret(true).required(true).add()
                .build();
    }

    @Override
    public void validateConfiguration(KeycloakSession session, RealmModel realm, ComponentModel config)
            throws ComponentValidationException {
        for (String name : List.of(CONFIG_VERIFY_URL, CONFIG_CLIENT_ID, CONFIG_CLIENT_SECRET)) {
            String value = config.get(name);
            if (value == null || value.isBlank()) {
                throw new ComponentValidationException("Bitte " + name + " angeben");
            }
        }
    }
}
