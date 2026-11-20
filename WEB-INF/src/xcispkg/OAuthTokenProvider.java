package xcispkg;

import com.microsoft.aad.msal4j.*;
import java.util.Collections;
import java.util.concurrent.CompletableFuture;

public class OAuthTokenProvider {

    private final String tenantId = System.getenv("AAD_TENANT_ID");
    private final String clientId = System.getenv("AAD_CLIENT_ID");
    private final String clientSecret = System.getenv("AAD_CLIENT_SECRET");

    public String getAccessToken() throws Exception {
        System.out.println("Requesting access token from Azure AD for tenant: " + tenantId);
        System.out.println("Client ID: " + clientId);
        System.out.println("Client Secret: " + clientSecret);
        String token;

    try{
        ConfidentialClientApplication app = ConfidentialClientApplication.builder(
                clientId,
                ClientCredentialFactory.createFromSecret(clientSecret))
            .authority("https://login.microsoftonline.com/" + tenantId)
            .build();
        System.out.println("ConfidentialClientApplication created successfully for tenant: " + tenantId);

        ClientCredentialParameters params = ClientCredentialParameters.builder(
                Collections.singleton("https://outlook.office365.com/.default"))
            .build();
        System.out.println("ClientCredentialParameters created successfully for tenant: " + tenantId);

        CompletableFuture<IAuthenticationResult> future = app.acquireToken(params);
        token = future.get().accessToken();
        System.out.println("Access token obtained successfully for tenant: " + tenantId);
    }
    catch (Throwable t)
    {
            System.err.println("Failed to acquire access token from Azure AD for tenant: " + tenantId);
            t.printStackTrace();
            throw new RuntimeException("Failed to acquire access token", t);
    }
    /*catch (Exception e)
    {
            System.err.println("Failed to acquire access token from Azure AD for tenant: " + tenantId);
            e.printStackTrace();
            throw new RuntimeException("Failed to acquire access token", e);
    }
    */
    
    return token;
    }
}