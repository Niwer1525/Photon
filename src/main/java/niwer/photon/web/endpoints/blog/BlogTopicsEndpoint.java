package niwer.photon.web.endpoints.blog;

import java.util.concurrent.TimeUnit;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.objects.IPayloadProvider;
import niwer.photon.sql.blog.BlogTopicsTable;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.IEndpoint;

public class BlogTopicsEndpoint implements IEndpoint {

    @Override public String path() { return "/blog/topics"; }

    @Override public HttpMethod method() { return HttpMethod.GET; }

    @Override
    public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 15, TimeUnit.MINUTES);

        final Language LANGUAGE = Language.fromString(handler.queryParam("lang"));
        handler.status(HttpStatus.OK).json(IPayloadProvider.payloadCollection(BlogTopicsTable.getAllForLanguage(LANGUAGE))); // Return all blog topics with their labels in the requested language
    }
}
