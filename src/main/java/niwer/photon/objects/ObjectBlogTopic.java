package niwer.photon.objects;

import java.util.regex.Pattern;

import com.google.gson.annotations.SerializedName;

import niwer.photon.util.TranslationManager.Language;
import niwer.queryon.SQLSerializable;
import niwer.queryon.tables.api.IColumnField;

public class ObjectBlogTopic extends SQLSerializable<ObjectBlogTopic> implements IPayloadProvider {

    private static final Pattern SLUG_PATTERN = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");

    @IColumnField(name = "slug", primaryKey = true, notNull = true, charLimit = 64)
    private String slug;

    @SerializedName("label_en")
    @IColumnField(name = "label_en", notNull = true, charLimit = 100)
    private String labelEn;

    @SerializedName("label_fr")
    @IColumnField(name = "label_fr", notNull = true, charLimit = 100)
    private String labelFr;

    public String getSlug() { return slug; }

    public String getLabelEn() { return labelEn; }

    public String getLabelFr() { return labelFr; }

    public String label(Language language) {
        return language == Language.FRENCH ? labelFr : labelEn;
    }

    /**
     * Validates the slug format.
     * A valid slug consists of lowercase letters, numbers, and hyphens, and must not exceed 64 characters in length.
     * 
     * @param slug The slug to validate.
     * @return True if the slug is valid, false otherwise.
     */
    public static boolean isValidSlug(String slug) {
        return slug != null && slug.length() <= 64 && SLUG_PATTERN.matcher(slug).matches();
    }

    public record AssignedTopicPayload(String slug, String label) implements IPayloadProvider {}

    public record TopicCountPayload(
        String slug,
        String label,
        @SerializedName("post_count") int postCount
    ) implements IPayloadProvider {}

    public record TopicListPayload(
        String slug,
        @SerializedName("label_en") String labelEn,
        @SerializedName("label_fr") String labelFr,
        @SerializedName("post_count") int postCount
    ) implements IPayloadProvider {}
}
