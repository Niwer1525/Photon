package niwer.photon.web.endpoints.stripe;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.lumen.Console;
import niwer.photon.Directories;
import niwer.photon.PhotonEngine;
import niwer.photon.objects.ObjectProduct;
import niwer.photon.objects.store.ObjectConsent;
import niwer.photon.sql.store.PurchaseConsentTable;
import niwer.photon.util.PhotonLogTypes;
import niwer.photon.util.PolicyVersions;
import niwer.photon.util.stripe.StripeHelper;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.IEndpoint;

public class StripeCreatePurchaseSessionEndpoint implements IEndpoint {

    @Override public String path() { return "/stripe/create_purchase_session"; }

    @Override public HttpMethod method() { return HttpMethod.POST; }

    @Override
    public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 15, TimeUnit.SECONDS);

        try {
            /* Fetch the price ID from the request */
            final String PRICE_ID = handler.formParam("price_id");
            if (PRICE_ID == null || PRICE_ID.isBlank()) {
                handler.status(HttpStatus.BAD_REQUEST).result("Missing price_id parameter");
                return;
            }

            /* Fetch the product by its Stripe price ID */
            final ObjectProduct PRODUCT = Directories.config().productByStripePriceId(PRICE_ID);
            if (PRODUCT == null) {
                handler.status(HttpStatus.BAD_REQUEST).result("Invalid price_id parameter");
                return;
            }

            /* Ensure the user has accepted the terms and conditions */
            final boolean TERMS = "true".equalsIgnoreCase(handler.formParam("accept_terms"));
            final boolean IMMEDIATE = "true".equalsIgnoreCase(handler.formParam("immediate_access"));
            if (!TERMS || (PRODUCT.isSubscription() && !IMMEDIATE)) {
                handler.status(HttpStatus.BAD_REQUEST).result("Missing consent");
                return;
            }

            PolicyVersions.refresh(); // Refresh the terms of sale from the remote source
            final PolicyVersions.Policy TERMS_DOC = PolicyVersions.termsOfSale();
            if (TERMS_DOC == null) {
                handler.status(HttpStatus.SERVICE_UNAVAILABLE).result("Terms unavailable");
                return;
            }
            if (!TERMS_DOC.version().equals(handler.formParam("terms_version"))) {
                handler.status(HttpStatus.CONFLICT).result("Terms have changed");
                return;
            }
            
            /* Create a new Stripe session */
            final String CONSENT_ID = UUID.randomUUID().toString();
            final SessionCreateParams.Mode SESSION_MODE = PRODUCT.isSubscription() ? SessionCreateParams.Mode.SUBSCRIPTION : SessionCreateParams.Mode.PAYMENT;
            final SessionCreateParams SESSIONS_PARAMS = SessionCreateParams.builder()
                .setMode(SESSION_MODE)
                .addLineItem(SessionCreateParams.LineItem.builder()
                    .setPrice(PRICE_ID)
                    .setQuantity(1L)
                    .build())
                .setManagedPayments(SessionCreateParams.ManagedPayments.builder()
                    .setEnabled(true)
                    .build())
                .putMetadata("consent_id", CONSENT_ID) // Link the session to the consent record
                .setSuccessUrl("https://niwer.dev/panel?token={CHECKOUT_SESSION_ID}")
                // .setSuccessUrl("http://localhost:3000/panel?token={CHECKOUT_SESSION_ID}")
                .build();

            final Session SESSION = StripeHelper.stripeClient().v1().checkout().sessions().create(SESSIONS_PARAMS);

            /* Record the purchase consent */
            PurchaseConsentTable.record(new ObjectConsent(CONSENT_ID, SESSION.getId(), PRICE_ID, TERMS_DOC, "1", IMMEDIATE));

            handler.status(HttpStatus.OK).json(Map.of("url", SESSION.getUrl()));
            Console.log("Created Stripe purchase session for price_id %s (Product: %s)", PRICE_ID, PRODUCT.name()).type(PhotonLogTypes.STRIPE).container(PhotonEngine.LOGGER).send();
        } catch (Exception e) {
            IEndpoint.handleException(StripeCreatePurchaseSessionEndpoint.class, handler, e);
        }
    }
}