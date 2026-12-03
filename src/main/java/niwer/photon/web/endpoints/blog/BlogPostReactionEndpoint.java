package niwer.photon.web.endpoints.blog;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.lumen.Console;
import niwer.photon.PhotonEngine;
import niwer.photon.objects.IPayloadProvider;
import niwer.photon.objects.ObjectBlogPost;
import niwer.photon.objects.ObjectBlogPostReaction.ReactionType;
import niwer.photon.sql.BlogPostReactionsTable;
import niwer.photon.sql.BlogPostsTable;
import niwer.photon.util.PhotonLogTypes;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.EndpointUtils;
import niwer.photon.web.endpoints.IEndpoint;

public class BlogPostReactionEndpoint implements IEndpoint {

    public static final String VISITOR_COOKIE = "photon_blog_visitor";

    @Override public String path() { return "/blog/posts/{slug}/reactions"; }

    @Override public HttpMethod method() { return HttpMethod.POST; }

    @Override
    public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 30, TimeUnit.MINUTES);

        final String SLUG = handler.pathParam("slug");
        if (SLUG == null || SLUG.isBlank()) {
            handler.status(HttpStatus.BAD_REQUEST).result("Missing slug parameter");
            return;
        }

        /* Get the blog post by its slug */
        final ObjectBlogPost POST = BlogPostsTable.getPublishedPostBySlug(SLUG, Language.fromString(handler.queryParam("lang")));
        if (POST == null) {
            handler.status(HttpStatus.NOT_FOUND).result("Blog post not found");
            return;
        }

        /* Get the reaction request from the body */
        final ReactionRequest REQUEST;
        try {
            REQUEST = handler.bodyAsClass(ReactionRequest.class);
        } catch (Exception e) {
            handler.status(HttpStatus.BAD_REQUEST).result("Invalid reaction request");
            return;
        }
        if (REQUEST == null) {
            handler.status(HttpStatus.BAD_REQUEST).result("Missing reaction type");
            return;
        }

        /* Validate the reaction type */
        final ReactionType TYPE = ReactionType.fromId(REQUEST.type());
        if (TYPE == null) {
            handler.status(HttpStatus.BAD_REQUEST).result("Unsupported reaction type");
            return;
        }

        /* Get or create a visitor ID */
        try {
            final String VISITOR_ID = EndpointUtils.getOrCreateVisitorId(handler, VISITOR_COOKIE);
            BlogPostReactionsTable.setReaction(POST.getId(), VISITOR_ID, TYPE);
            handler.status(HttpStatus.OK).json(Map.of("reactions",IPayloadProvider.payloadCollection(BlogPostReactionsTable.getReactionsForPost(POST.getId(), VISITOR_ID))));
            Console.log("Received reaction for blog post (Id: %d, Slug: %s (for lang: %s), Visitor ID: %s, Reaction: %s)", POST.getId(), POST.getSlug(), POST.getLang(), VISITOR_ID, TYPE).container(PhotonEngine.LOGGER).type(PhotonLogTypes.WEB_SERVER).send();
        } catch (Exception e) {
            IEndpoint.handleException(BlogPostReactionEndpoint.class, handler, e);
        }
    }

    private record ReactionRequest(String type) {}
}
