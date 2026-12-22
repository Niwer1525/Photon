package niwer.photon.sql.blog;

import java.util.List;

import niwer.photon.PhotonEngine;
import niwer.photon.objects.ObjectBlogPost;
import niwer.photon.objects.ObjectBlogTopic;
import niwer.photon.objects.ObjectBlogTopic.TopicCountPayload;
import niwer.photon.objects.ObjectBlogTopic.TopicListPayload;
import niwer.photon.util.TranslationManager.Language;
import niwer.queryon.DataBase;
import niwer.queryon.queries.Expressions;
import niwer.queryon.queries.interaction.DeletionManager;
import niwer.queryon.queries.interaction.InsertionManager;
import niwer.queryon.queries.interaction.SelectionManager;
import niwer.queryon.queries.interaction.UpdateManager;
import niwer.queryon.tables.Table;

public class BlogTopicsTable extends Table {

    public BlogTopicsTable(DataBase db) {
        super(db);
        this.addColumnsFromClass(ObjectBlogTopic.class).execute();
    }

    @Override
    public String name() {
        return "blog_topics";
    }

    /**
     * Retrieves a blog topic by its slug.
     * 
     * @param slug The slug of the blog topic to retrieve.
     * @return The ObjectBlogTopic corresponding to the provided slug, or null if not found.
     */
    public static ObjectBlogTopic getBySlug(String slug) {
        return SelectionManager.select(PhotonEngine.DATA_BASE, BlogTopicsTable.class)
            .where(Expressions.isEqualTo("slug", slug))
            .executeSerializable(ObjectBlogTopic.class);
    }

    /**
     * Retrieves all blog topics from the database, ordered by their slug in ascending order.
     * 
     * @return A list of all ObjectBlogTopic instances in the database.
     */
    public static List<ObjectBlogTopic> getAll() {
        return SelectionManager.select(PhotonEngine.DATA_BASE, BlogTopicsTable.class)
            .orderBy("slug", SelectionManager.EnumOrder.ASC)
            .executeList(ObjectBlogTopic.class);
    }

    /**
     * Retrieves all blog topics along with their associated published post counts for a specific language.
     * 
     * @param language The language for which to retrieve the post counts.
     * @return A list of TopicListPayload instances containing the topic details and their respective post counts.
     */
    public static List<TopicListPayload> getAllWithPostCounts(Language language) {
        final java.util.Map<String, Integer> COUNTS = getPublishedPostCounts(language);
        return getAll().stream()
            .map(topic -> new TopicListPayload(
                topic.getSlug(),
                topic.getLabelEn(),
                topic.getLabelFr(),
                COUNTS.getOrDefault(topic.getSlug(), 0)
            ))
            .toList();
    }

    /**
     * Retrieves all blog topics along with their associated published post counts for a specific language.
     * 
     * @param language The language for which to retrieve the post counts.
     * @return A list of TopicCountPayload instances containing the topic details and their respective post counts.
     */
    public static List<TopicCountPayload> getAllForLanguage(Language language) {
        final java.util.Map<String, Integer> COUNTS = getPublishedPostCounts(language);
        return getAll().stream()
            .map(topic -> new TopicCountPayload(
                topic.getSlug(),
                topic.label(language),
                COUNTS.getOrDefault(topic.getSlug(), 0)
            ))
            .toList();
    }

    private static java.util.Map<String, Integer> getPublishedPostCounts(Language language) {
        final List<ObjectBlogPost> POSTS = BlogPostsTable.getAllPublishedPosts(language);
        final java.util.Map<String, Integer> COUNTS = new java.util.HashMap<>();
        for (ObjectBlogPost post : POSTS) {
            for (ObjectBlogTopic.AssignedTopicPayload topic : post.getTopics()) COUNTS.merge(topic.slug(), 1, Integer::sum);
        }
        return COUNTS;
    }

    /**
     * Saves a blog topic to the database. If a topic with the same slug already exists, it updates the existing record with the new labels.
     * 
     * @param slug The unique identifier for the blog topic.
     * @param labelEn The English label for the blog topic.
     * @param labelFr The French label for the blog topic.
     */
    public static void save(String slug, String labelEn, String labelFr) {
        InsertionManager.insert(PhotonEngine.DATA_BASE, BlogTopicsTable.class, "slug", "label_en", "label_fr")
            .row(slug, labelEn, labelFr)
            .onConflictDoUpdate(
                UpdateManager.update(PhotonEngine.DATA_BASE, BlogTopicsTable.class)
                    .set("label_en", labelEn)
                    .set("label_fr", labelFr)
            )
            .execute();
    }

    /**
     * Deletes a blog topic from the database based on its slug. This method also removes any associated topic assignments in the BlogPostTopicsTable.
     * 
     * @param slug The slug of the blog topic to delete.
     */
    public static void delete(String slug) {
        BlogPostTopicsTable.deleteForTopic(slug);
        DeletionManager.delete(PhotonEngine.DATA_BASE, BlogTopicsTable.class)
            .where(Expressions.isEqualTo("slug", slug))
            .execute();
    }
}
