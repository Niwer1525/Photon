package niwer.photon.web.endpoints.stripe;

import java.util.concurrent.TimeUnit;

import com.stripe.Stripe;
import com.stripe.model.Price;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionRetrieveParams;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.Directories;
import niwer.photon.objects.ObjectPurchase;
import niwer.photon.sql.store.PurchaseTable;
import niwer.photon.util.stripe.StripeHelper;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.EndpointUtils;
import niwer.photon.web.endpoints.IEndpoint;

/**
 * This endpoint handles the retrieval of a Stripe Checkout Session and its associated purchase information.
 * It validates the provided session ID, retrieves the session details from Stripe, and creates or retrieves a pending purchase in the local database.
 */
public class StripeSyncPurchaseSessionEndpoint implements IEndpoint {

    @Override public String path() { return "/stripe/purchase_session"; } //TODO set to : sync_purchase_session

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
                
                /* Extract the price and product information */
                final Price PRICE = (SESSION.getLineItems() != null && !SESSION.getLineItems().getData().isEmpty()) ? SESSION.getLineItems().getData().get(0).getPrice() : null;
                final String PRODUCT_ID = StripeHelper.resolveProductId(PRICE);
                
                /* Extract the customer information */
                final String EMAIL = StripeHelper.resolveEmail(SESSION.getCustomerObject(), SESSION.getCustomerDetails());
                final String NAME = StripeHelper.resolveName(SESSION.getCustomerObject(), SESSION.getCustomerDetails());
                final String TOKEN = SESSION.getClientReferenceId() != null && !SESSION.getClientReferenceId().isBlank() ? SESSION.getClientReferenceId() : SESSION.getId();
    
                /* Create or retrieve a pending purchase */
                final ObjectPurchase PURCHASE = PurchaseTable.createOrRetrievePendingPurchase(TOKEN, SESSION.getId(), EMAIL, NAME, PRODUCT_ID);
                if (PURCHASE == null) {
                    handler.status(HttpStatus.INTERNAL_SERVER_ERROR).result("Failed to seed purchase session");
                    return;
                }
                handler.status(HttpStatus.OK).json(PURCHASE.payload());
            } catch (Exception e) {
                handler.status(HttpStatus.BAD_GATEWAY).result("Failed to resolve checkout session: " + e.getMessage());
            }
        } catch (Exception e) {
            IEndpoint.handleException(StripeSyncPurchaseSessionEndpoint.class, handler, e);
        }
    }
}