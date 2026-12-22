package niwer.photon.web.endpoints.blog;

import java.util.List;
import java.util.concurrent.TimeUnit;

import com.beust.jcommander.internal.Lists;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.objects.IPayloadProvider;
import niwer.photon.objects.ObjectBlogPost;
import niwer.photon.sql.blog.BlogPostsTable;
import niwer.photon.sql.blog.BlogTopicsTable;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.IEndpoint;

public class PostsEndpoint implements IEndpoint {

    @Override public String path() { return "/blog/posts"; }

    @Override public HttpMethod method() { return HttpMethod.GET; }

    @Override public void handle(Context handler) {
        try {
            IEndpoint.setupRateLimit(handler, 15, TimeUnit.MINUTES);
    
            final Language LANGUAGE = Language.fromString(handler.queryParam("lang"));
            final String TOPIC = handler.queryParam("topic");
            if (TOPIC != null && BlogTopicsTable.getBySlug(TOPIC) == null) {
                handler.status(HttpStatus.BAD_REQUEST).result("Unknown blog topic");
                return;
            }
    
            List<ObjectBlogPost> posts = BlogPostsTable.getAllPublishedPosts(LANGUAGE);
            if (TOPIC != null && posts != null) { // Filter posts by the specified topic if provided
                posts = posts.stream()
                    .filter(post -> post.getTopics().stream().anyMatch(topic -> topic.slug().equals(TOPIC)))
                    .toList();
            }
            if(posts == null || posts.isEmpty()) posts = Lists.newArrayList();
            
            handler.status(HttpStatus.OK).json(IPayloadProvider.payloadCollection(posts));
        } catch (Exception e) {
            IEndpoint.handleException(PostsEndpoint.class, handler, e);
        }
    }
}