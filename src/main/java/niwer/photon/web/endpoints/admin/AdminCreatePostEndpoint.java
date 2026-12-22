package niwer.photon.web.endpoints.admin;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import niwer.lumen.Console;
import niwer.photon.PhotonEngine;
import niwer.photon.sql.blog.BlogPostSourcesTable;
import niwer.photon.sql.blog.BlogPostTopicsTable;
import niwer.photon.sql.blog.BlogPostsTable;
import niwer.photon.sql.blog.BlogPostsTable.BlogPostStatus;
import niwer.photon.util.PhotonLogTypes;
import niwer.photon.util.TranslationManager.Language;
import niwer.photon.util.session.SessionManager;
import niwer.photon.util.summaries.MarkdownSummaryUtils;
import niwer.photon.web.HttpMethod;
import niwer.photon.web.endpoints.IEndpoint;

public class AdminCreatePostEndpoint implements IEndpoint {

    @Override public String path() { return "/admin/blog/posts/create"; }

    @Override public HttpMethod method() { return HttpMethod.POST; }

    @Override public void handle(Context handler) {
        IEndpoint.setupRateLimit(handler, 5, TimeUnit.MINUTES);
    
        try {
            if (SessionManager.requireAdministrator(handler) == null) return;

            final BlogPostPayload PAYLOAD = handler.bodyAsClass(BlogPostPayload.class);
            if(PAYLOAD == null || !PAYLOAD.isValid() || !PAYLOAD.sourcesAreValid() || !PAYLOAD.topicsAreValid()) {
                handler.status(HttpStatus.BAD_REQUEST).result("Invalid payload");
                return;
            }

            final LocalDateTime PUBLISHED_AT = PAYLOAD.draft() ? null : (PAYLOAD.isScheduled() ? PAYLOAD.getScheduledAt() : LocalDateTime.now()); // If draft, published_at is null. If scheduled, use the provided date. Otherwise, use the current date and time.
            Console.debug("Checking if the post is scheduled: scheduled_at = %s", PAYLOAD.getScheduledAt());
            final BlogPostStatus STATUS = PAYLOAD.draft() ? BlogPostStatus.DRAFT : (PAYLOAD.getScheduledAt() != null ? BlogPostStatus.SCHEDULED : BlogPostStatus.PUBLISHED); // Determine the status based on whether it's a draft, scheduled, or published.

            /* Sources */
            BlogPostSourcesTable.replaceForPost(PAYLOAD.slug().toLowerCase().replace(" ", "-"), PAYLOAD.sourceData());

            /* French variant */
            BlogPostsTable.createPost(
                PAYLOAD.slug(),
                Language.FRENCH,
                STATUS,
                PUBLISHED_AT,
                PAYLOAD.title_fr(),
                PAYLOAD.frenchSummary(),
                PAYLOAD.content_fr()
            );

            /* English variant */
            BlogPostsTable.createPost(
                PAYLOAD.slug(),
                Language.ENGLISH,
                STATUS,
                PUBLISHED_AT,
                PAYLOAD.title_en(),
                PAYLOAD.englishSummary(),
                PAYLOAD.content_en()
            );

            /* Assign topics */
            BlogPostTopicsTable.replaceForPost(PAYLOAD.slug().toLowerCase().replace(" ", "-"), PAYLOAD.topics());

            /* Send notification */
            handler.status(HttpStatus.OK).result("Blog post created successfully");
            Console.log("Blog post (%s) %s!", PAYLOAD.slug(), STATUS).container(PhotonEngine.LOGGER).type(PhotonLogTypes.WEB_SERVER).send();
        } catch (Exception e) {
            IEndpoint.handleException(AdminCreatePostEndpoint.class, handler, e);
        }
    }

    private static final record BlogPostPayload(
        boolean draft,
        String slug,
        String scheduled_at,

        String title_fr,
        String title_en,

        String summary_fr,
        String summary_en,

        String content_fr,
        String content_en,
        List<SourcePayload> sources,
        List<String> topics
    ) {

        /**
         * Checks if the payload is valid by ensuring that all required fields are non-null and non-blank.
         * Required fields include `slug`, `title_fr`, `title_en`, `content_fr`, and `content_en`.
         * 
         * Summaries and scheduled_at are optional and do not affect the validity of the payload.
         * 
         * @return true if the payload is valid; false otherwise.
         */
        public boolean isValid() {
            return slug != null && !slug.isBlank() &&
                   title_fr != null && !title_fr.isBlank() &&
                   title_en != null && !title_en.isBlank() &&
                   content_fr != null && !content_fr.isBlank() &&
                   content_en != null && !content_en.isBlank();
        }

        public boolean sourcesAreValid() {
            if (sources == null) return true;
            return sources.stream().allMatch(SourcePayload::isValid);
        }

        public boolean topicsAreValid() {
            return BlogPostTopicsTable.areValidTopicSlugs(topics);
        }

        public List<BlogPostSourcesTable.SourceData> sourceData() {
            if (sources == null) return List.of();
            return sources.stream().map(SourcePayload::toData).toList();
        }

        public boolean isScheduled() {
            return scheduled_at != null && !scheduled_at.isBlank();
        }

        public String frenchSummary() {
            final boolean HAS_FR_SUMMARY = summary_fr != null && !summary_fr.isBlank();
            return HAS_FR_SUMMARY ? summary_fr : MarkdownSummaryUtils.summarize(content_fr, 2);
        }

        public String englishSummary() {
            final boolean HAS_EN_SUMMARY = summary_en != null && !summary_en.isBlank();
            return HAS_EN_SUMMARY ? summary_en : MarkdownSummaryUtils.summarize(content_en, 2);
        }

        public LocalDateTime getScheduledAt() {
            if (!isScheduled()) return null;
            try {
                if (scheduled_at.contains("T")) return LocalDateTime.parse(scheduled_at);
                return LocalDate.parse(scheduled_at).atStartOfDay();
            } catch (Exception e) {
                Console.log("Error while parsing scheduled date " + scheduled_at, e).error().container(PhotonEngine.LOGGER).type(PhotonLogTypes.WEB_SERVER).send();
                e.printStackTrace();
                return null;
            }
        }

        private static final record SourcePayload(String date, String url, List<String> authors) {
            public boolean isValid() {
                if (date == null || url == null || url.isBlank()) return false;
                try {
                    LocalDate.parse(date);
                    final String SCHEME = URI.create(url).getScheme();
                    return ("http".equalsIgnoreCase(SCHEME) || "https".equalsIgnoreCase(SCHEME))
                        && (authors == null || authors.stream().allMatch(author -> author != null && !author.isBlank()));
                } catch (Exception e) {
                    return false;
                }
            }

            public BlogPostSourcesTable.SourceData toData() {
                return new BlogPostSourcesTable.SourceData(LocalDate.parse(date), url, authors == null ? List.of() : authors);
            }
        }
    }
}