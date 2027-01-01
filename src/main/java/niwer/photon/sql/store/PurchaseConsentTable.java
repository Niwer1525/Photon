package niwer.photon.sql.store;

import niwer.photon.PhotonEngine;
import niwer.photon.objects.store.ObjectConsent;
import niwer.queryon.DataBase;
import niwer.queryon.QueryonException;
import niwer.queryon.queries.interaction.InsertionManager;
import niwer.queryon.tables.Table;

public class PurchaseConsentTable extends Table {

    public PurchaseConsentTable(DataBase db) {
        super(db);
        this.addColumnsFromClass(ObjectConsent.class).execute();
    }

    @Override public String name() { return "PurchaseConsent"; }

	public static void record(ObjectConsent consent) {
        try {
            InsertionManager.insert(PhotonEngine.DATA_BASE, PurchaseConsentTable.class, consent).execute();
        } catch (QueryonException e) {
            throw new IllegalStateException("Failed to record purchase consent: " + e.getMessage() + ". We can't continue processing this purchase.", e);
        }
    }
}