package app.blaulichtplaner.keycloak;

import java.util.Locale;
import java.util.Optional;

import org.keycloak.component.ComponentModel;
import org.keycloak.credential.CredentialInput;
import org.keycloak.credential.CredentialInputValidator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.credential.PasswordCredentialModel;
import org.keycloak.storage.StorageId;
import org.keycloak.storage.UserStorageProvider;
import org.keycloak.storage.user.UserLookupProvider;

/**
 * Validates logins against Blaulichtplaner. Every email address is treated as
 * a possible user; only the password check calls Blaulichtplaner. This way the
 * login does not reveal which email addresses exist.
 */
public class BlpUserStorageProvider implements UserStorageProvider, UserLookupProvider, CredentialInputValidator {

    private final KeycloakSession session;
    private final ComponentModel model;
    private final BlpVerifyClient verifyClient;

    public BlpUserStorageProvider(KeycloakSession session, ComponentModel model, BlpVerifyClient verifyClient) {
        this.session = session;
        this.model = model;
        this.verifyClient = verifyClient;
    }

    @Override
    public UserModel getUserById(RealmModel realm, String id) {
        return getUserByUsername(realm, StorageId.externalId(id));
    }

    @Override
    public UserModel getUserByUsername(RealmModel realm, String username) {
        UserModel result = null;
        if (username != null && username.contains("@")) {
            result = new BlpUserAdapter(session, realm, model, username.trim().toLowerCase(Locale.ROOT));
        }
        return result;
    }

    @Override
    public UserModel getUserByEmail(RealmModel realm, String email) {
        return getUserByUsername(realm, email);
    }

    @Override
    public boolean supportsCredentialType(String credentialType) {
        return PasswordCredentialModel.TYPE.equals(credentialType);
    }

    @Override
    public boolean isConfiguredFor(RealmModel realm, UserModel user, String credentialType) {
        return supportsCredentialType(credentialType);
    }

    @Override
    public boolean isValid(RealmModel realm, UserModel user, CredentialInput input) {
        boolean result = false;
        if (supportsCredentialType(input.getType()) && input.getChallengeResponse() != null) {
            Optional<BlpVerifyClient.VerifiedUser> verifiedUser =
                    verifyClient.verify(user.getUsername(), input.getChallengeResponse());
            if (verifiedUser.isPresent()) {
                BlpUserAdapter.updateFrom(user, verifiedUser.get());
                result = true;
            }
        }
        return result;
    }

    @Override
    public void close() {
        // nothing to close, the http client is shared by the factory
    }
}
