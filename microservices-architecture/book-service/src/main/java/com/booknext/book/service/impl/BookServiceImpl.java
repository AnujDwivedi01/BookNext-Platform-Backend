package com.booknext.book.service.impl;

import com.booknext.book.dto.BookDTO;
import com.booknext.book.entity.Book;
import com.booknext.book.exception.ResourceNotFoundException;
import com.booknext.book.repository.BookRepository;
import com.booknext.book.service.BookService;
import lombok.RequiredArgsConstructor;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {

    private final BookRepository bookRepository;

    private final ModelMapper mapper;

    @Override
    public BookDTO addBook(BookDTO dto) {
        Book book = mapper.map(dto, Book.class);
        book.setCreatedAt(LocalDateTime.now());
        return mapper.map(bookRepository.save(book), BookDTO.class);
    }

    @Override
    public List<BookDTO> getAllBooks() {
        return bookRepository.findAll()
                .stream()
                .map(book -> mapper.map(book, BookDTO.class))
                .toList();
    }

    @Override
    public Book getBookById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id: " + id));
    }

    @Override
    public Book updateBook(Long id, Book book) {
        Book existing = getBookById(id);

        existing.setTitle(book.getTitle());
        existing.setAuthor(book.getAuthor());
        existing.setCategory(book.getCategory());
        existing.setPrice(book.getPrice());
        existing.setStock(book.getStock());

        return bookRepository.save(existing);
    }

    @Override
    public void deleteBook(Long id) {
        bookRepository.deleteById(id);
    }
}