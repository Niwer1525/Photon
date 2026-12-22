package niwer.photon.sql.blog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class BlogPostViewsTableTest {

    @Test
    void viewKeysAreRepeatableForTheSameBrowserAndDay() {
        final LocalDate DATE = LocalDate.of(2026, 12, 3);
        final String VISITOR_ID = "b70ec18c-6ba9-4c62-9f4b-9fd77a6c76af";

        assertEquals(
            BlogPostViewsTable.createViewKey(12, VISITOR_ID, DATE),
            BlogPostViewsTable.createViewKey(12, VISITOR_ID, DATE)
        );
    }

    @Test
    void viewKeysCannotLinkBrowsersAcrossDays() {
        final String VISITOR_ID = "b70ec18c-6ba9-4c62-9f4b-9fd77a6c76af";

        final String FIRST_DAY = BlogPostViewsTable.createViewKey(12, VISITOR_ID, LocalDate.of(2026, 12, 3));
        final String NEXT_DAY = BlogPostViewsTable.createViewKey(12, VISITOR_ID, LocalDate.of(2026, 12, 4));

        assertNotEquals(FIRST_DAY, NEXT_DAY);
        assertFalse(FIRST_DAY.contains(VISITOR_ID));
        assertFalse(NEXT_DAY.contains(VISITOR_ID));
    }

    @Test
    void viewKeysCannotLinkDifferentPosts() {
        final String VISITOR_ID = "b70ec18c-6ba9-4c62-9f4b-9fd77a6c76af";
        final LocalDate DATE = LocalDate.of(2026, 12, 3);

        assertNotEquals(
            BlogPostViewsTable.createViewKey(12, VISITOR_ID, DATE),
            BlogPostViewsTable.createViewKey(13, VISITOR_ID, DATE)
        );
    }
}
