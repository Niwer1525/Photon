package niwer.photon.sql.blog;

import java.time.LocalDate;
import java.time.ZoneOffset;

import niwer.photon.Directories;
import niwer.photon.PhotonEngine;
import niwer.photon.objects.ObjectBlogPostView;
import niwer.photon.util.HashUtils;
import niwer.queryon.DataBase;
import niwer.queryon.queries.Expressions;
import niwer.queryon.queries.QueryManager;
import niwer.queryon.queries.interaction.DeletionManager;
import niwer.queryon.queries.interaction.InsertionManager;
import niwer.queryon.queries.interaction.SelectionManager;
import niwer.queryon.tables.Table;

public class BlogPostViewsTable extends Table {

    public static final String VISITOR_COOKIE = "photon_blog_viewer";
    private static volatile LocalDate lastPrunedDate;

    public BlogPostViewsTable(DataBase db) {
        super(db);
        this.addColumnsFromClass(ObjectBlogPostView.class).execute();
    }

    @Override
    public String name() {
        return "blog_post_views";
    }

    /* TODO: This function may be removed when Queryon support for triggers is added */
    public static void installCounterTrigger() {
        QueryManager.query(PhotonEngine.DATA_BASE, """
            CREATE TRIGGER IF NOT EXISTS blog_post_views_increment_count
            AFTER INSERT ON blog_post_views
            BEGIN
                UPDATE blog_posts SET view_count = view_count + 1 WHERE id = NEW.post_id;
            END
            """);
    }

    public static long recordView(int postId, String visitorId) {
        final LocalDate VIEW_DATE = LocalDate.now(ZoneOffset.UTC);
        final String VIEW_KEY = createViewKey(postId, visitorId, VIEW_DATE);

        pruneExpiredViews(VIEW_DATE);

        InsertionManager.insertOrIgnore(PhotonEngine.DATA_BASE, BlogPostViewsTable.class,
                "view_key", "post_id", "viewed_on")
            .row(VIEW_KEY, postId, VIEW_DATE.toString())
            .execute();

        return SelectionManager.select(PhotonEngine.DATA_BASE, BlogPostsTable.class, "view_count")
            .where(Expressions.isEqualTo("id", postId))
            .executePrimitive(Long.class);
    }

    private static void pruneExpiredViews(LocalDate today) {
        if (lastPrunedDate != null && !today.isAfter(lastPrunedDate)) return;
        synchronized (BlogPostViewsTable.class) {
            if (lastPrunedDate != null && !today.isAfter(lastPrunedDate)) return;
            DeletionManager.delete(PhotonEngine.DATA_BASE, BlogPostViewsTable.class)
                .where(Expressions.isLessThan("viewed_on", today))
                .execute();
            lastPrunedDate = today;
        }
    }

    static String createViewKey(int postId, String visitorId, LocalDate viewDate) {
        if (visitorId == null || visitorId.isBlank()) throw new IllegalArgumentException("Visitor id cannot be blank.");
        final String DAILY_HASH = HashUtils.hmac(postId + ":" + viewDate + ":" + visitorId, Directories.config().getHmacSecretBytes());
        return postId + ":" + viewDate + ":" + DAILY_HASH;
    }
}
