package com.booknext.book.entity;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class BookCoverageTest {

    private void assertEquality(Object o1, Object o2, boolean expected) {
        boolean result = o1.equals(o2);
        assertEquals(expected, result);
    }

    @Test
    void testLombokCoverage_Part1() {
        LocalDateTime now = LocalDateTime.now();
        Book book1 = new Book();
        book1.setId(1L);
        book1.setTitle("Title");
        book1.setAuthor("Author");
        book1.setCategory("Cat");
        book1.setPrice(10.0);
        book1.setStock(5);
        book1.setCreatedAt(now);

        Book book2 = new Book(1L, "Title", "Author", "Cat", 10.0, 5, now);
        
        assertEquals(1L, book1.getId());
        assertEquals("Title", book1.getTitle());
        assertEquals("Author", book1.getAuthor());
        assertEquals("Cat", book1.getCategory());
        assertEquals(10.0, book1.getPrice());
        assertEquals(5, book1.getStock());
        assertEquals(now, book1.getCreatedAt());

        // Equals
        assertEquality(book1, book1, true);
        assertEquality(book1, book2, true);
        assertEquality(book1, null, false);
        assertEquality(book1, new Object(), false);
        
        // canEqual
        assertTrue(book1.canEqual(book2));
        assertFalse(book1.canEqual(new Object()));
    }

    @Test
    void testLombokCoverage_Part2() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime later = now.plusDays(1);
        
        Book book1 = new Book(1L, "Title", "Author", "Cat", 10.0, 5, now);
        Book bookNull1 = new Book();
        Book bookNull2 = new Book();

        // Null checks
        assertEquality(bookNull1, bookNull2, true);
        assertEquality(book1, bookNull1, false);
        assertEquality(bookNull1, book1, false);

        // Individual field diffs
        assertEquality(book1, Book.builder().id(2L).title("Title").author("Author").category("Cat").price(10.0).stock(5).createdAt(now).build(), false);
        assertEquality(book1, Book.builder().id(1L).title("T2").author("Author").category("Cat").price(10.0).stock(5).createdAt(now).build(), false);
        assertEquality(book1, Book.builder().id(1L).title("Title").author("A2").category("Cat").price(10.0).stock(5).createdAt(now).build(), false);
        assertEquality(book1, Book.builder().id(1L).title("Title").author("Author").category("C2").price(10.0).stock(5).createdAt(now).build(), false);
        assertEquality(book1, Book.builder().id(1L).title("Title").author("Author").category("Cat").price(99.0).stock(5).createdAt(now).build(), false);
        assertEquality(book1, Book.builder().id(1L).title("Title").author("Author").category("Cat").price(10.0).stock(99).createdAt(now).build(), false);
        assertEquality(book1, Book.builder().id(1L).title("Title").author("Author").category("Cat").price(10.0).stock(5).createdAt(later).build(), false);

        // Builder toString
        assertNotNull(Book.builder().id(1L).toString());

        // hashCode
        Book book2 = new Book(1L, "Title", "Author", "Cat", 10.0, 5, now);
        assertEquals(book1.hashCode(), book2.hashCode());
        assertNotEquals(book1.hashCode(), bookNull1.hashCode());
        
        // toString
        assertNotNull(book1.toString());
        assertNotNull(bookNull1.toString());
    }
}
