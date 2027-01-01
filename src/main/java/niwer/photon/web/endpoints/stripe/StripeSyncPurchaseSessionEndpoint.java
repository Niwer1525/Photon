package niwer.photon.web.endpoints.stripe;

import java.util.concurrent.TimeUnit;

import com.stripe.Stripe;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionRetrieveParams;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.Directories;
import niwer.photon.objects.ObjectPurchase;
import niwer.photon.sql.store.PurchaseTable;
import niwer.photon.util.stripe.StripePurchaseStatus;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.EndpointUtils;
import niwer.photon.web.endpoints.IEndpoint;

/**
 * This endpoint handles the retrieval of a Stripe Checkout Session and its associated purchase information.
 * It validates the provided session ID, retrieves the session details from Stripe, and creates or retrieves a pending purchase in the local database.
 */
public class StripeSyncPurchaseSessionEndpoint implements IEndpoint {

    @Override public String path() { return "/stripe/sync_purchase_session"; }

    @Override public HttpMethod method() { return HttpMethod.POST; }

    @Override
    public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 15, TimeUnit.SECONDS);

        try {
            final String SESSION_ID = EndpointUtils.firstNonBlank(
                handler.formParam("checkoutSessionId"),
                handler.formParam("token"),
                handler.queryParam("checkoutSessionId"),
                handler.queryParam("token")
            );
            if (SESSION_ID == null || SESSION_ID.isBlank()) {
                handler.status(HttpStatus.BAD_REQUEST).result("Missing checkout session id");
                return;
            }
            
            /* Retrieve the Stripe API key from the configuration */
            final String API_KEY = Directories.config().stripe_api_key;
            if (API_KEY == null || API_KEY.isBlank()) {
                handler.status(HttpStatus.INTERNAL_SERVER_ERROR).result("stripe_api_key is not configured");
                return;
            }
            Stripe.apiKey = API_KEY;
    
            try {
                /* Retrieve the session details from Stripe */
                final SessionRetrieveParams PARAMS = SessionRetrieveParams.builder().addExpand("line_items").addExpand("customer").build();
                final Session SESSION = Session.retrieve(SESSION_ID.trim(), PARAMS, null);
                                
                /* Create or retrieve a pending purchase */
                if (!"paid".equalsIgnoreCase(SESSION.getPaymentStatus()) && !"no_payment_required".equalsIgnoreCase(SESSION.getPaymentStatus())) {
                    handler.status(HttpStatus.PAYMENT_REQUIRED).result("Checkout session not paid");
                    return;
                }
                ObjectPurchase purchase = PurchaseTable.getByCheckoutSessionId(SESSION.getId());
                if (purchase == null || purchase.status() == StripePurchaseStatus.PENDING) purchase = PurchaseTable.upsertCompletedPurchase(SESSION);
                handler.status(HttpStatus.OK).json(purchase.payload());
            } catch (Exception e) {
                handler.status(HttpStatus.BAD_GATEWAY).result("Failed to resolve checkout session: " + e.getMessage());
            }
        } catch (Exception e) {
            IEndpoint.handleException(StripeSyncPurchaseSessionEndpoint.class, handler, e);
        }
    }
}