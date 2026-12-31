package niwer.photon.sql.blog;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import niwer.photon.Directories;
import niwer.photon.PhotonEngine;
import niwer.photon.objects.ObjectBlogPostReaction;
import niwer.photon.objects.ObjectBlogPostReaction.ReactionSummary;
import niwer.photon.objects.ObjectBlogPostReaction.ReactionType;
import niwer.photon.util.HashUtils;
import niwer.queryon.DataBase;
import niwer.queryon.queries.Expressions;
import niwer.queryon.queries.interaction.InsertionManager;
import niwer.queryon.queries.interaction.SelectionManager;
import niwer.queryon.queries.interaction.UpdateManager;
import niwer.queryon.tables.Table;

public class BlogPostReactionsTable extends Table {

    public BlogPostReactionsTable(DataBase db) {
        super(db);
        this.addColumnsFromClass(ObjectBlogPostReaction.class).execute();
    }

    @Override
    public String name() {
        return "blog_post_reactions";
    }

    private static String visitorHash(int postId, String visitorId) {
        return HashUtils.hmac("reaction:" + postId + ":" + visitorId, Directories.config().getHmacSecretBytes());
    }

    /**
     * Set the reaction for a given post id and visitor id. If a reaction already exists for the given post and visitor, it will be updated to the new type.
     * 
     * @param postId The ID of the blog post for which to set the reaction.
     * @param visitorId The ID of the visitor for whom to set the reaction.
     * @param type The type of reaction to set for the given post and visitor.
     */
    public static void setReaction(int postId, String visitorId, ReactionType type) {
        final String HASHED_VISITOR_ID = visitorHash(postId, visitorId);
        final String VOTE_KEY = postId + ":" + HASHED_VISITOR_ID;
        InsertionManager.insert(PhotonEngine.DATA_BASE, BlogPostReactionsTable.class, "vote_key", "post_id", "visitor_id", "reaction_type")
            .row(VOTE_KEY, postId, HASHED_VISITOR_ID, type.id())
            .onConflictDoUpdate(
                UpdateManager.update(PhotonEngine.DATA_BASE, BlogPostReactionsTable.class)
                    .set("reaction_type", type.id())
                    .where(Expressions.isEqualTo("vote_key", VOTE_KEY))
            )
            .execute();
    }

    /**
     * Get the reactions for a given post id, along with the count of each reaction type and whether the visitor has reacted.
     * 
     * @param postId The ID of the blog post for which to retrieve reactions.
     * @param visitorId The ID of the visitor for whom to check if they have reacted.
     * @return A list of reaction summaries.
     */
    public static List<ReactionSummary> getReactionsForPost(int postId, String visitorId) {
        /* Get all reactions for a post id */
        final List<ObjectBlogPostReaction> REACTIONS = SelectionManager.select(PhotonEngine.DATA_BASE, BlogPostReactionsTable.class)
            .where(Expressions.isEqualTo("post_id", postId))
            .executeList(ObjectBlogPostReaction.class);

        final Map<String, Integer> COUNTS = new HashMap<>();
        String selectedType = null;
        for (ObjectBlogPostReaction reaction : REACTIONS) {
            COUNTS.merge(reaction.getReactionType(), 1, Integer::sum);
            final String HASH = visitorId == null ? null : visitorHash(postId, visitorId);
            if (HASH != null && HASH.equals(reaction.getVisitorId())) selectedType = reaction.getReactionType();
        }

        final String SELECTED_TYPE = selectedType;
        return Arrays.stream(ReactionType.values())
            .map(type -> new ReactionSummary(type.id(), type.icon(), COUNTS.getOrDefault(type.id(), 0), type.id().equals(SELECTED_TYPE)))
            .toList();
    }
}
