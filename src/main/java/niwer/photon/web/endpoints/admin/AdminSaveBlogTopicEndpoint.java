package niwer.photon.web.endpoints.admin;

import java.util.concurrent.TimeUnit;

import com.google.gson.annotations.SerializedName;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.photon.objects.ObjectBlogTopic;
import niwer.photon.sql.blog.BlogTopicsTable;
import niwer.photon.util.session.SessionManager;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.IEndpoint;

public class AdminSaveBlogTopicEndpoint implements IEndpoint {

    @Override public String path() { return "/admin/blog/topics/save"; }

    @Override public HttpMethod method() { return HttpMethod.POST; }

    @Override
    public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 20, TimeUnit.MINUTES);
        if (SessionManager.requireAdministrator(handler) == null) return;

        /* Parse the request body */
        final TopicRequest REQUEST;
        try {
            REQUEST = handler.bodyAsClass(TopicRequest.class);
        } catch (Exception e) {
            e.printStackTrace();
            handler.status(HttpStatus.BAD_REQUEST).result("Invalid topic payload");
            return;
        }

        /* Validate the request */
        if (REQUEST == null || !REQUEST.isValid()) {
            handler.status(HttpStatus.BAD_REQUEST).result("A valid slug and English and French labels are required");
            return;
        }

        try {
            /* Save the blog topic */
            BlogTopicsTable.save(REQUEST.slug(), REQUEST.label_en().trim(), REQUEST.label_fr().trim());
            handler.status(HttpStatus.OK).json(BlogTopicsTable.getBySlug(REQUEST.slug()).payload());
        } catch (Exception e) {
            IEndpoint.handleException(AdminSaveBlogTopicEndpoint.class, handler, e);
        }
    }

    private record TopicRequest(
        String slug,
        @SerializedName("label_en") String label_en,
        @SerializedName("label_fr") String label_fr
    ) {

        private boolean isLabelValid(String label) {
            return label != null && !label.isBlank() && label.length() <= 100;
        }

        /**
         * Validates the topic request to ensure that the slug and labels meet the required criteria.
         * 
         * @return true if the slug is valid and both labels are non-null, non-blank, and within the character limit; false otherwise.
         */
        public boolean isValid() {
            return ObjectBlogTopic.isValidSlug(slug) && isLabelValid(label_en) && isLabelValid(label_fr);
        }
    }
}
