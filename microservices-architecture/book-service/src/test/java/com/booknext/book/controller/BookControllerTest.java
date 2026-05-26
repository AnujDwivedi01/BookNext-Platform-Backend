package com.booknext.book.controller;

import com.booknext.book.dto.BookDTO;
import com.booknext.book.entity.Book;
import com.booknext.book.service.BookService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookControllerTest {

    @Mock
    private BookService bookService;

    @InjectMocks
    private BookController bookController;

    @Test
    void addBook_delegates() {
        BookDTO dto = new BookDTO(null, "t", "a", "c", 10.0, 5);
        BookDTO out = new BookDTO(1L, "t", "a", "c", 10.0, 5);
        when(bookService.addBook(dto)).thenReturn(out);
        assertEquals(1L, bookController.addBook(dto).getId());
    }

    @Test
    void getAllBooks_delegates() {
        when(bookService.getAllBooks()).thenReturn(List.of());
        assertTrue(bookController.getAllBooks().isEmpty());
    }

    @Test
    void getBook_delegates() {
        Book b = Book.builder().id(1L).title("t").build();
        when(bookService.getBookById(1L)).thenReturn(b);
        assertEquals(b, bookController.getBook(1L));
    }

    @Test
    void updateBook_delegates() {
        Book b = Book.builder().id(1L).title("x").build();
        when(bookService.updateBook(1L, b)).thenReturn(b);
        assertEquals(b, bookController.updateBook(1L, b));
    }

    @Test
    void deleteBook_delegates() {
        assertEquals("Book deleted successfully", bookController.deleteBook(1L));
        verify(bookService).deleteBook(1L);
    }
}
