package com.booknext.book.dto;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BookDtoCoverageTest {

    private void assertEquality(Object o1, Object o2, boolean expected) {
        boolean result = o1.equals(o2);
        assertEquals(expected, result);
    }

    @Test
    void testLombokCoverage_Part1() {
        BookDTO dto1 = new BookDTO();
        dto1.setId(1L);
        dto1.setTitle("Title");
        dto1.setAuthor("Author");
        dto1.setCategory("Cat");
        dto1.setPrice(10.0);
        dto1.setStock(5);

        BookDTO dto2 = new BookDTO(1L, "Title", "Author", "Cat", 10.0, 5);

        assertEquals(1L, dto1.getId());
        assertEquals("Title", dto1.getTitle());
        assertEquals("Author", dto1.getAuthor());
        assertEquals("Cat", dto1.getCategory());
        assertEquals(10.0, dto1.getPrice());
        assertEquals(5, dto1.getStock());

        // equals branches
        assertEquality(dto1, dto1, true);
        assertEquality(dto1, dto2, true);
        assertEquality(dto1, null, false);
        assertEquality(dto1, new Object(), false);
        
        // canEqual
        assertTrue(dto1.canEqual(dto2));
        assertFalse(dto1.canEqual(new Object()));
    }

    @Test
    void testLombokCoverage_Part2() {
        BookDTO dto1 = new BookDTO(1L, "Title", "Author", "Cat", 10.0, 5);
        BookDTO dtoNull1 = new BookDTO();
        BookDTO dtoNull2 = new BookDTO();
        
        // Null branches
        assertEquality(dtoNull1, dtoNull2, true);
        assertEquality(dto1, dtoNull1, false);
        assertEquality(dtoNull1, dto1, false);
        
        // specific field differences
        BookDTO dtoDiffTitle = new BookDTO(1L, "T2", "Author", "Cat", 10.0, 5);
        assertEquality(dto1, dtoDiffTitle, false);
        
        BookDTO dtoDiffAuthor = new BookDTO(1L, "Title", "A2", "Cat", 10.0, 5);
        assertEquality(dto1, dtoDiffAuthor, false);

        BookDTO dtoDiffCat = new BookDTO(1L, "Title", "Author", "C2", 10.0, 5);
        assertEquality(dto1, dtoDiffCat, false);

        BookDTO dtoDiffPrice = new BookDTO(1L, "Title", "Author", "Cat", 99.0, 5);
        assertEquality(dto1, dtoDiffPrice, false);

        BookDTO dtoDiffStock = new BookDTO(1L, "Title", "Author", "Cat", 10.0, 99);
        assertEquality(dto1, dtoDiffStock, false);

        // hashCode
        assertEquals(dto1.hashCode(), new BookDTO(1L, "Title", "Author", "Cat", 10.0, 5).hashCode());
        assertNotEquals(dto1.hashCode(), dtoNull1.hashCode());
        
        // toString
        assertNotNull(dto1.toString());
        assertNotNull(dtoNull1.toString());
    }
}
