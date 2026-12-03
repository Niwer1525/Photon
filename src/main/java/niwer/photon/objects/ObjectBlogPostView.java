package niwer.photon.objects;

import niwer.queryon.SQLSerializable;
import niwer.queryon.tables.api.IColumnField;

public class ObjectBlogPostView extends SQLSerializable<ObjectBlogPostView> {

    @IColumnField(name = "id", primaryKey = true, autoIncrement = true)
    private Integer id;

    @IColumnField(name = "view_key", notNull = true, unique = true, charLimit = 128)
    private String viewKey;

    @IColumnField(name = "post_id", notNull = true)
    private Integer postId;

    @IColumnField(name = "viewed_on", notNull = true, charLimit = 10)
    private String viewedOn;
}
