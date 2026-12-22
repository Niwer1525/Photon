package niwer.photon.web.endpoints.admin;

import java.util.concurrent.TimeUnit;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.sql.blog.BlogTopicsTable;
import niwer.photon.util.session.SessionManager;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.IEndpoint;

public class AdminDeleteBlogTopicEndpoint implements IEndpoint {

    @Override public String path() { return "/admin/blog/topics/{slug}"; }

    @Override public HttpMethod method() { return HttpMethod.DELETE; }

    @Override
    public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 10, TimeUnit.MINUTES);
        if (SessionManager.requireAdministrator(handler) == null) return;

        /* Get the slug from the path parameters */
        final String SLUG = handler.pathParam("slug");
        if (BlogTopicsTable.getBySlug(SLUG) == null) { // Check if the topic exists
            handler.status(HttpStatus.NOT_FOUND).result("Blog topic not found");
            return;
        }

        try {
            /* Delete the blog topic */
            BlogTopicsTable.delete(SLUG);
            handler.status(HttpStatus.OK).result("Blog topic deleted successfully");
        } catch (Exception e) {
            IEndpoint.handleException(AdminDeleteBlogTopicEndpoint.class, handler, e);
        }
    }
}
