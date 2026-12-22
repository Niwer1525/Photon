package niwer.photon.sql;

import niwer.photon.PhotonEngine;
import niwer.photon.objects.ObjectMail;
import niwer.queryon.queries.interaction.InsertionManager;
import niwer.queryon.tables.Table;

/**
 * This class saves sent emails to the database for future reference.
 */
public class MailTable extends Table {

    public MailTable() {
        super(PhotonEngine.DATA_BASE);
        this.addColumnsFromClass(ObjectMail.class).execute();
    }

    @Override public String name() { return "Mail"; }

    /**
     * Saves a sent email to the database with the provided subject and the current timestamp.
     * 
     * @param subject The subject of the sent email to be saved in the database.
     */
    public static void saveMail(String subject) {
        final var MAIL = new ObjectMail(subject, System.currentTimeMillis());
        InsertionManager.insert(PhotonEngine.DATA_BASE, MailTable.class, MAIL);
    }
}
