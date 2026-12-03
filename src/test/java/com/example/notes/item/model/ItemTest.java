package com.example.notes.item.model;

import com.example.notes.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItemTest {

    private static final String TITLE_ERROR = "Title must contain text and fit within 255 characters.";
    private static final String CONTENT_ERROR = "Content exceeds the UTF-8 byte limit for a note.";
    private static final String LONGEST_TITLE = "📝".repeat(255);
    private static final String LARGEST_CONTENT = "ą".repeat(32_767) + "x";

    private final User owner = new User("owner", "hash");

    @Test
    void acceptsTitlesAndContentAtTheLimits() {
        Item item = new Item(owner, LONGEST_TITLE, LARGEST_CONTENT);
        assertThat(item.getTitle()).isEqualTo(LONGEST_TITLE);
        assertThat(item.getContent()).isEqualTo(LARGEST_CONTENT);

        item.changeTitle("A");
        item.changeContent(null);
        assertThat(item.getTitle()).isEqualTo("A");
        assertThat(item.getContent()).isNull();

        item.changeTitle(LONGEST_TITLE);
        item.changeContent(LARGEST_CONTENT);
        assertThat(item.getTitle()).isEqualTo(LONGEST_TITLE);
        assertThat(item.getContent()).isEqualTo(LARGEST_CONTENT);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\t\n"})
    void rejectsMissingOrBlankTitles(String title) {
        assertTitleRejected(title);
    }

    @Test
    void rejectsTitlesLongerThan255CodePoints() {
        assertTitleRejected("📝".repeat(256));
        assertTitleRejected("a".repeat(256));
    }

    @Test
    void rejectsContentLongerThan65535Utf8Bytes() {
        String tooLarge = LARGEST_CONTENT + "x";
        assertThatThrownBy(() -> new Item(owner, "Title", tooLarge))
                .isInstanceOf(InvalidItemException.class).hasMessage(CONTENT_ERROR);

        Item item = new Item(owner, "Title", "Kept");
        assertThatThrownBy(() -> item.changeContent(tooLarge))
                .isInstanceOf(InvalidItemException.class).hasMessage(CONTENT_ERROR);
        assertThat(item.getContent()).isEqualTo("Kept");
    }

    private void assertTitleRejected(String title) {
        assertThatThrownBy(() -> new Item(owner, title, null))
                .isInstanceOf(InvalidItemException.class).hasMessage(TITLE_ERROR);

        Item item = new Item(owner, "Kept", null);
        assertThatThrownBy(() -> item.changeTitle(title))
                .isInstanceOf(InvalidItemException.class).hasMessage(TITLE_ERROR);
        assertThat(item.getTitle()).isEqualTo("Kept");
    }
}
