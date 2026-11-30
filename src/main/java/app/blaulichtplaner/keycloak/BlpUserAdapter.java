package app.blaulichtplaner.keycloak;

import org.keycloak.component.ComponentModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage;

/**
 * Keycloak user backed by a Blaulichtplaner user. The username is the email
 * address. Names and the Blaulichtplaner ids are stored in Keycloak's
 * federated storage after each successful login.
 */
public class BlpUserAdapter extends AbstractUserAdapterFederatedStorage {

    public static final String ATTRIBUTE_UID = "blpUid";
    public static final String ATTRIBUTE_COMPANY_ID = "blpCompanyId";
    public static final String ATTRIBUTE_COMPANY_LABEL = "blpCompanyLabel";

    private final String username;

    public BlpUserAdapter(KeycloakSession session, RealmModel realm, ComponentModel storageProviderModel,
                          String username) {
        super(session, realm, storageProviderModel);
        this.username = username;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public void setUsername(String username) {
        // the username is the email address in Blaulichtplaner and cannot be changed in Keycloak
    }

    /**
     * Copies the verified Blaulichtplaner data to the user. Keycloak passes a
     * wrapped user (e.g. the cache layer) to the provider, therefore the data is
     * set through the {@link UserModel} interface and not on the adapter itself.
     */
    static void updateFrom(UserModel user, BlpVerifyClient.VerifiedUser verifiedUser) {
        user.setEmail(verifiedUser.email());
        user.setEmailVerified(true);
        user.setFirstName(verifiedUser.firstName());
        user.setLastName(verifiedUser.lastName());
        user.setSingleAttribute(ATTRIBUTE_UID, verifiedUser.uid());
        user.setSingleAttribute(ATTRIBUTE_COMPANY_ID, verifiedUser.companyId());
        if (verifiedUser.companyLabel() != null) {
            user.setSingleAttribute(ATTRIBUTE_COMPANY_LABEL, verifiedUser.companyLabel());
        }
    }
}
