package niwer.photon.objects;

import niwer.queryon.SQLSerializable;
import niwer.queryon.tables.api.IColumnField;

public class ObjectBlogPostTopic extends SQLSerializable<ObjectBlogPostTopic> {

    @IColumnField(name = "id", primaryKey = true, autoIncrement = true)
    private Integer id;

    @IColumnField(name = "post_slug", notNull = true, charLimit = 255, uniqueGroup = "post_topic")
    private String postSlug;

    @IColumnField(name = "topic_slug", notNull = true, charLimit = 64, uniqueGroup = "post_topic")
    private String topicSlug;

    public String getPostSlug() { return postSlug; }

    public String getTopicSlug() { return topicSlug; }
}
