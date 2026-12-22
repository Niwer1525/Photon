package niwer.photon.sql.blog;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import niwer.photon.PhotonEngine;
import niwer.photon.objects.ObjectBlogPostTopic;
import niwer.photon.objects.ObjectBlogTopic;
import niwer.photon.objects.ObjectBlogTopic.AssignedTopicPayload;
import niwer.photon.util.TranslationManager.Language;
import niwer.queryon.DataBase;
import niwer.queryon.queries.Expressions;
import niwer.queryon.queries.interaction.DeletionManager;
import niwer.queryon.queries.interaction.InsertionManager;
import niwer.queryon.queries.interaction.SelectionManager;
import niwer.queryon.tables.Table;

public class BlogPostTopicsTable extends Table {

    public BlogPostTopicsTable(DataBase db) {
        super(db);
        this.addColumnsFromClass(ObjectBlogPostTopic.class).execute();
    }

    @Override
    public String name() {
        return "blog_post_topics";
    }

    /**
     * Retrieves a list of assigned topic payloads for a specific blog post identified by its slug and the desired language.
     * 
     * @param postSlug The slug of the blog post for which to retrieve assigned topics.
     * @param language The language in which to retrieve the topic labels.
     * @return A list of assigned topic payloads associated with the specified blog post. If no topics are assigned, an empty list is returned.
     */
    public static List<AssignedTopicPayload> getForPost(String postSlug, Language language) {
        return getTopicSlugsForPost(postSlug).stream()
            .map(BlogTopicsTable::getBySlug)
            .filter(java.util.Objects::nonNull)
            .map(topic -> new AssignedTopicPayload(topic.getSlug(), topic.label(language)))
            .toList();
    }

    /**
     * Retrieves a list of topic slugs associated with a specific blog post identified by its slug.
     * 
     * @param postSlug The slug of the blog post for which to retrieve associated topic slugs.
     * @return A list of topic slugs associated with the specified blog post. If no topics are associated, an empty list is returned.
     */
    public static List<String> getTopicSlugsForPost(String postSlug) {
        return SelectionManager.select(PhotonEngine.DATA_BASE, BlogPostTopicsTable.class)
            .where(Expressions.isEqualTo("post_slug", postSlug))
            .executeList(ObjectBlogPostTopic.class)
            .stream()
            .map(ObjectBlogPostTopic::getTopicSlug)
            .toList();
    }

    /**
     * Replaces the topic assignments for a given blog post with a new list of topic slugs.
     * This method first deletes all existing assignments for the specified post slug and then inserts new assignments based on the provided list of topic slugs.
     * The list of topic slugs must be valid, meaning it should not contain duplicates and each slug must correspond to an existing blog topic.
     * 
     * @param postSlug The slug of the blog post for which to replace topic assignments.
     * @param topicSlugs The new list of topic slugs to assign to the blog post. This list can be null or empty, which will result in no topic assignments for the post.
     */
    public static void replaceForPost(String postSlug, List<String> topicSlugs) {
        if (postSlug == null || postSlug.isBlank()) throw new IllegalArgumentException("Post slug cannot be blank.");
        if (!areValidTopicSlugs(topicSlugs)) throw new IllegalArgumentException("Unknown or duplicate blog topic.");

        final Set<String> UNIQUE_SLUGS = topicSlugs == null ? Set.of() : new LinkedHashSet<>(topicSlugs);
        DeletionManager.delete(PhotonEngine.DATA_BASE, BlogPostTopicsTable.class)
            .where(Expressions.isEqualTo("post_slug", postSlug))
            .execute();

        for (String topicSlug : UNIQUE_SLUGS) {
            InsertionManager.insert(PhotonEngine.DATA_BASE, BlogPostTopicsTable.class, "post_slug", "topic_slug")
                .row(postSlug, topicSlug)
                .execute();
        }
    }

    /**
     * Deletes all topic assignments for a given topic slug.
     * 
     * @param topicSlug The slug of the topic for which to delete assignments.
     */
    public static void deleteForTopic(String topicSlug) {
        DeletionManager.delete(PhotonEngine.DATA_BASE, BlogPostTopicsTable.class)
            .where(Expressions.isEqualTo("topic_slug", topicSlug))
            .execute();
    }

    /**
     * Checks if the provided list of topic slugs is valid. A valid list is either null or contains unique slugs that exist in the BlogTopicsTable.
     * 
     * @param topicSlugs The list of topic slugs to validate.
     * @return true if the list is valid, false otherwise.
     */
    public static boolean areValidTopicSlugs(List<String> topicSlugs) {
        return topicSlugs == null || (new LinkedHashSet<>(topicSlugs).size() == topicSlugs.size()
            && topicSlugs.stream().allMatch(slug -> ObjectBlogTopic.isValidSlug(slug) && BlogTopicsTable.getBySlug(slug) != null));
    }
}
