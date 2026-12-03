package niwer.photon.objects;

import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.annotations.SerializedName;

import niwer.queryon.SQLSerializable;
import niwer.queryon.tables.api.IColumnField;

public class ObjectBlogPostReaction extends SQLSerializable<ObjectBlogPostReaction> implements IPayloadProvider {

    @IColumnField(name = "id", primaryKey = true, autoIncrement = true)
    private Integer id;

    @IColumnField(name = "vote_key", notNull = true, unique = true, charLimit = 64)
    private String voteKey;

    @IColumnField(name = "post_id", notNull = true)
    private Integer postId;

    @IColumnField(name = "visitor_id", notNull = true, charLimit = 36)
    private String visitorId;

    @SerializedName("type")
    @IColumnField(name = "reaction_type", notNull = true, charLimit = 16)
    private String reactionType;

    public String getVisitorId() { return visitorId; }

    public String getReactionType() { return reactionType; }

    @Override
    public Map<String, Object> payload() {
        final Map<String, Object> PAYLOAD = new LinkedHashMap<>();
        final ReactionType TYPE = ReactionType.fromId(reactionType);
        PAYLOAD.put("type", reactionType);
        PAYLOAD.put("icon", TYPE == null ? null : TYPE.icon());
        return PAYLOAD;
    }

    public enum ReactionType {
        LIKE("like", "thumbs-up"),
        LOVE("love", "heart"),
        LAUGH("laugh", "laugh"),
        WOW("wow", "surprise"),
        SAD("sad", "frown"),
        ANGRY("angry", "angry");

        private final String id;
        private final String icon;

        ReactionType(String id, String icon) {
            this.id = id;
            this.icon = icon;
        }

        public String id() { return id; }

        public String icon() { return icon; }

        public static ReactionType fromId(String id) {
            if (id == null) return null;
            for (ReactionType type : values()) {
                if (type.id.equals(id)) return type;
            }
            return null;
        }
    }

    public record ReactionSummary(String type, String icon, int count, boolean selected) implements IPayloadProvider {}
}
