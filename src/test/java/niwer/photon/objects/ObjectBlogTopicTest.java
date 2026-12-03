package niwer.photon.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ObjectBlogTopicTest {

    @Test
    void acceptsOnlyLowercaseKebabCaseTopicSlugs() {
        assertTrue(ObjectBlogTopic.isValidSlug("web-development"));
        assertFalse(ObjectBlogTopic.isValidSlug("Web-Development"));
        assertFalse(ObjectBlogTopic.isValidSlug("web development"));
        assertFalse(ObjectBlogTopic.isValidSlug("web--development"));
    }

    @Test
    void topicPayloadUsesExplicitApiFields() {
        final ObjectBlogTopic.TopicCountPayload PAYLOAD =
            new ObjectBlogTopic.TopicCountPayload("security", "Security", 3);

        assertEquals(3, PAYLOAD.payload().get("post_count"));
    }
}
