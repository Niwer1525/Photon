package niwer.photon.objects;

import com.google.gson.annotations.SerializedName;

import niwer.queryon.SQLSerializable;
import niwer.queryon.tables.api.IColumnField;

/**
 * The objective is to track sent emails while keeping the database privacy-friendly.
 * This class is designed to store essential information about sent emails, such as the subject and timestamp, without retaining sensitive content like the email body or recipient details.
 * This approach ensures that while we can monitor email activity for operational purposes, we do not compromise user privacy by storing potentially sensitive information.
 */
public class ObjectMail extends SQLSerializable<ObjectMail> {

    @SerializedName("id")
    @IColumnField(name = "id", primaryKey = true, autoIncrement = true)
    private int id;

    @SerializedName("subject")
    @IColumnField(name = "subject", notNull = true)
    private String subject;

    @SerializedName("timestamp")
    @IColumnField(name = "timestamp", notNull = true)
    private long timestamp;

    public ObjectMail() {}

    public ObjectMail(String subject, long timestamp) {
        this.subject = subject;
        this.timestamp = timestamp;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

}
