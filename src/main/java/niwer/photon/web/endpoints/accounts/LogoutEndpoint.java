package niwer.photon.web.endpoints.accounts;

import java.util.concurrent.TimeUnit;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.util.session.SessionManager;
import niwer.photon.util.session.SessionScope;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.EndpointUtils;
import niwer.photon.web.endpoints.IEndpoint;

public class LogoutEndpoint implements IEndpoint {

    @Override public String path() { return "/accounts/logout"; }

    @Override public HttpMethod method() { return HttpMethod.POST; }

    @Override
    public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 5, TimeUnit.MINUTES);

        try {
            /* Try to login as admin first */
            for(final SessionScope SCOPE : SessionScope.values()) {
                final String TOKEN = SCOPE.extractToken(handler);
                if(TOKEN == null || TOKEN.isBlank()) continue;
    
                SessionManager.logout(TOKEN, SCOPE);
            }
    
            EndpointUtils.deleteCookie(handler, "photon_admin", true);
            EndpointUtils.deleteCookie(handler, "photon_csrf", false);
            handler.status(HttpStatus.OK);
        } catch (Exception e) {
            IEndpoint.handleException(LogoutEndpoint.class, handler, e);
        }
    }
}