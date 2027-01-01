package niwer.photon.objects.store;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import niwer.photon.util.PolicyVersions;
import niwer.queryon.SQLSerializable;
import niwer.queryon.tables.api.IColumnField;

public class ObjectConsent extends SQLSerializable<ObjectConsent> {

    @IColumnField(name = "consent_id", notNull = true, primaryKey = true)
    private String consent_id;

    @IColumnField(name = "price_id", notNull = true)
    private String price_id;

    @IColumnField(name = "session_id", notNull = true)
    private String session_id;

    @IColumnField(name = "terms_version", notNull = true)
    private String terms_version;

    @IColumnField(name = "terms_sha256_english", notNull = true)
    private String terms_sha256_english;

    @IColumnField(name = "terms_sha256_french", notNull = true)
    private String terms_sha256_french;

    @IColumnField(name = "wording_version", notNull = true)
    private String wording_version; // Checkbox wording version, in case we change the wording of the checkbox without changing the terms themselves

    @IColumnField(name = "immediate_access", notNull = true)
    private boolean immediate_access;

    @IColumnField(name = "timestamp", notNull = true)
    private LocalDateTime timestamp;

    public ObjectConsent() {}

    public ObjectConsent(String consent_id, String price_id, String session_id, PolicyVersions.Policy policy, String wording_version, boolean immediate_access) {
        this.consent_id = consent_id;
        this.price_id = price_id;
        this.session_id = session_id;

        /* Store the policy information */
        this.terms_version = policy.version();
        this.terms_sha256_english = policy.sha256_english();
        this.terms_sha256_french = policy.sha256_french();

        this.wording_version = wording_version;
        this.immediate_access = immediate_access;
        this.timestamp = LocalDateTime.now(ZoneOffset.UTC); // Set the timestamp to the current time when the object is created
    }

    public String getConsentId() { return consent_id; }

    public String getSessionId() { return session_id; }

    public String getPriceId() { return price_id; }

    public String getTermsVersion() { return terms_version; }

    public String getTermsSha256English() { return terms_sha256_english; }

    public String getTermsSha256French() { return terms_sha256_french; }

    public String getWordingVersion() { return wording_version; }

    public boolean hasImmediateAccess() { return immediate_access; }
    
    public LocalDateTime getTimestamp() { return timestamp; }
}
