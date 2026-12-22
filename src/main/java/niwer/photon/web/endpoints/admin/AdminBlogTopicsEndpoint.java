package niwer.photon.web.endpoints.admin;

import java.util.concurrent.TimeUnit;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.objects.IPayloadProvider;
import niwer.photon.sql.blog.BlogTopicsTable;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.util.session.SessionManager;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.IEndpoint;

public class AdminBlogTopicsEndpoint implements IEndpoint {

    @Override public String path() { return "/admin/blog/topics"; }

    @Override public HttpMethod method() { return HttpMethod.GET; }

    @Override
    public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 30, TimeUnit.MINUTES);
        if (SessionManager.requireAdministrator(handler) == null) return;

        /* Retrieve all blog topics with their post counts in the specified language. */
        handler.status(HttpStatus.OK).json(IPayloadProvider.payloadCollection(
            BlogTopicsTable.getAllWithPostCounts(Language.fromString(handler.queryParam("lang")))
        ));
    }
}
