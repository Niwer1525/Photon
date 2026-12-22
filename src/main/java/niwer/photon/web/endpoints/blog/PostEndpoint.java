package niwer.photon.web.endpoints.blog;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.concurrent.TimeUnit;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.objects.ObjectBlogPost;
import niwer.photon.sql.blog.BlogPostReactionsTable;
import niwer.photon.sql.blog.BlogPostViewsTable;
import niwer.photon.sql.blog.BlogPostsTable;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.EndpointUtils;
import niwer.photon.web.endpoints.IEndpoint;

public class PostEndpoint implements IEndpoint {

    @Override public String path() { return "/blog/posts/{slug}"; }

    @Override public HttpMethod method() { return HttpMethod.GET; }

    @Override public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 15, TimeUnit.MINUTES);

        final String SLUG = handler.pathParam("slug");
        if(SLUG == null || SLUG.isBlank()) {
            handler.status(HttpStatus.BAD_REQUEST).result("Missing slug parameter");
            return;
        }

        /* Get the post by it's slug */
        final Language LANGUAGE = Language.fromString(handler.queryParam("lang"));
        final ObjectBlogPost POST = BlogPostsTable.getPublishedPostBySlug(SLUG, LANGUAGE);
        if(POST == null) {
            handler.status(HttpStatus.NOT_FOUND).result("Blog post not found");
            return;
        }
        
        /* Attach the reactions to the post */
        POST.setReactions(BlogPostReactionsTable.getReactionsForPost(POST.getId(), EndpointUtils.getVisitorId(handler, BlogPostReactionEndpoint.VISITOR_COOKIE)));

        /* Count at most one view per browser and UTC day */
        final Instant NOW = Instant.now();
        final LocalDate TODAY_UTC = NOW.atZone(ZoneOffset.UTC).toLocalDate();
        final Instant NEXT_UTC_DAY = TODAY_UTC.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        final int COOKIE_MAX_AGE = Math.toIntExact(Math.max(1, Duration.between(NOW, NEXT_UTC_DAY).toSeconds()));
        final String VISITOR_ID = EndpointUtils.getOrCreateVisitorId(handler, BlogPostViewsTable.VISITOR_COOKIE, COOKIE_MAX_AGE);
        POST.setViewCount(BlogPostViewsTable.recordView(POST.getId(), VISITOR_ID));
        
        /* Send the post to the client */
        handler.status(HttpStatus.OK).json(POST.payload());
    }
}