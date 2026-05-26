package com.booknext.book.service;

import com.booknext.book.dto.BookDTO;
import com.booknext.book.entity.Book;
import java.util.List;

public interface BookService {

    BookDTO addBook(BookDTO dto);

    List<BookDTO> getAllBooks();

    Book getBookById(Long id);

    Book updateBook(Long id, Book book);

    void deleteBook(Long id);
}