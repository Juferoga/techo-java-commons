package co.techo.commons.paging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PageTest {

    @Test
    void takesPageAndSizeFromTheRequest() {
        Page<String> page = Page.of(List.of("a", "b"), new PageRequest(2, 2), 7);

        assertEquals(new Page<>(List.of("a", "b"), 2, 2, 7), page);
    }

    @Test
    void canBeEmptyBeyondTheLastPage() {
        Page<String> page = Page.of(List.of(), new PageRequest(50, 20), 3);

        assertEquals(List.of(), page.items());
        assertEquals(3, page.total());
    }

    @Test
    void mapsTheItemsAndKeepsTheRest() {
        Page<Integer> page = new Page<>(List.of("a", "bb"), 1, 5, 7L).map(String::length);

        assertEquals(new Page<>(List.of(1, 2), 1, 5, 7L), page);
    }

    @Test
    void doesNotShareItsItems() {
        List<String> source = new ArrayList<>(List.of("a"));
        Page<String> page = new Page<>(source, 0, 20, 1);

        source.add("b");

        assertEquals(List.of("a"), page.items());
        assertThrows(UnsupportedOperationException.class, () -> page.items().add("c"));
    }

    @ParameterizedTest
    @CsvSource({"-1,20,0", "0,0,0", "0,101,0", "0,20,-1"})
    void rejectsImpossibleNumbers(int page, int size, long total) {
        assertThrows(IllegalArgumentException.class, () -> new Page<>(List.of(), page, size, total));
    }

    @Test
    void rejectsMoreItemsThanItsSize() {
        assertThrows(IllegalArgumentException.class, () -> new Page<>(List.of("a", "b"), 0, 1, 2));
    }

    @Test
    void rejectsNullItems() {
        assertThrows(NullPointerException.class, () -> new Page<String>(null, 0, 20, 0));
        assertThrows(NullPointerException.class, () -> new Page<>(Arrays.asList("a", null), 0, 20, 2));
    }
}
