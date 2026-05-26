package com.booknext.book;

import com.booknext.book.dto.BookDTO;
import com.booknext.book.entity.Book;
import com.booknext.book.exception.ResourceNotFoundException;
import com.booknext.book.repository.BookRepository;
import com.booknext.book.service.impl.BookServiceImpl;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookServiceImpl - Unit Tests")
class BookServiceImplTest {

    // ── System Under Test ─────────────────────────────────────────────────────
    @InjectMocks
    private BookServiceImpl bookService;

    // ── Mocks ─────────────────────────────────────────────────────────────────
    @Mock
    private BookRepository bookRepository;
    @Mock
    private ModelMapper mapper;

    // ── Reusable test data ────────────────────────────────────────────────────

    private Book sampleBook() {
        return Book.builder()
                .id(1L)
                .title("Clean Code")
                .author("Robert C. Martin")
                .category("Programming")
                .price(499.0)
                .stock(10)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private BookDTO sampleBookDTO() {
        BookDTO dto = new BookDTO();
        dto.setId(1L);
        dto.setTitle("Clean Code");
        dto.setAuthor("Robert C. Martin");
        dto.setCategory("Programming");
        dto.setPrice(499.0);
        dto.setStock(10);
        return dto;
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 1. ADD BOOK
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("addBook()")
    class AddBookTests {

        @Test
        @DisplayName("Success - book is saved and returned as DTO")
        void addBook_success() {
            BookDTO inputDTO = sampleBookDTO();
            Book bookEntity = sampleBook();
            BookDTO outputDTO = sampleBookDTO();

            when(mapper.map(inputDTO, Book.class)).thenReturn(bookEntity);
            when(bookRepository.save(bookEntity)).thenReturn(bookEntity);
            when(mapper.map(bookEntity, BookDTO.class)).thenReturn(outputDTO);

            BookDTO result = bookService.addBook(inputDTO);

            assertNotNull(result);
            assertEquals("Clean Code", result.getTitle());
            assertEquals("Robert C. Martin", result.getAuthor());
            assertEquals("Programming", result.getCategory());
            assertEquals(499.0, result.getPrice());
            assertEquals(10, result.getStock());

            verify(bookRepository).save(bookEntity);
        }

        @Test
        @DisplayName("Success - createdAt is set before saving")
        void addBook_setsCreatedAt() {
            BookDTO inputDTO = sampleBookDTO();
            Book bookEntity = sampleBook();
            bookEntity.setCreatedAt(null); // simulate no createdAt before save

            when(mapper.map(inputDTO, Book.class)).thenReturn(bookEntity);
            when(bookRepository.save(any(Book.class))).thenReturn(bookEntity);
            when(mapper.map(bookEntity, BookDTO.class)).thenReturn(sampleBookDTO());

            bookService.addBook(inputDTO);

            // createdAt must have been set before save was called
            ArgumentCaptor<Book> captor = ArgumentCaptor.forClass(Book.class);
            verify(bookRepository).save(captor.capture());
            assertNotNull(captor.getValue().getCreatedAt());
        }

        @Test
        @DisplayName("Success - book with minimum required fields is saved")
        void addBook_minimalFields() {
            BookDTO inputDTO = new BookDTO();
            inputDTO.setTitle("Java");
            inputDTO.setPrice(199.0);

            Book bookEntity = Book.builder()
                    .title("Java")
                    .price(199.0)
                    .build();

            BookDTO outputDTO = new BookDTO();
            outputDTO.setTitle("Java");
            outputDTO.setPrice(199.0);

            when(mapper.map(inputDTO, Book.class)).thenReturn(bookEntity);
            when(bookRepository.save(any(Book.class))).thenReturn(bookEntity);
            when(mapper.map(bookEntity, BookDTO.class)).thenReturn(outputDTO);

            BookDTO result = bookService.addBook(inputDTO);

            assertNotNull(result);
            assertEquals("Java", result.getTitle());
            assertEquals(199.0, result.getPrice());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 2. GET ALL BOOKS
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("getAllBooks()")
    class GetAllBooksTests {

        @Test
        @DisplayName("Success - returns list of BookDTOs when books exist")
        void getAllBooks_returnsList() {
            Book book1 = sampleBook();
            Book book2 = Book.builder()
                    .id(2L).title("Effective Java").author("Joshua Bloch")
                    .category("Programming").price(599.0).stock(5).build();

            BookDTO dto1 = sampleBookDTO();
            BookDTO dto2 = new BookDTO(2L, "Effective Java", "Joshua Bloch", "Programming", 599.0, 5);

            when(bookRepository.findAll()).thenReturn(List.of(book1, book2));
            when(mapper.map(book1, BookDTO.class)).thenReturn(dto1);
            when(mapper.map(book2, BookDTO.class)).thenReturn(dto2);

            List<BookDTO> result = bookService.getAllBooks();

            assertNotNull(result);
            assertEquals(2, result.size());
            assertEquals("Clean Code", result.get(0).getTitle());
            assertEquals("Effective Java", result.get(1).getTitle());
        }

        @Test
        @DisplayName("Success - returns empty list when no books exist")
        void getAllBooks_emptyList() {
            when(bookRepository.findAll()).thenReturn(Collections.emptyList());

            List<BookDTO> result = bookService.getAllBooks();

            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Success - returns single book list")
        void getAllBooks_singleBook() {
            Book book = sampleBook();
            BookDTO dto = sampleBookDTO();

            when(bookRepository.findAll()).thenReturn(List.of(book));
            when(mapper.map(book, BookDTO.class)).thenReturn(dto);

            List<BookDTO> result = bookService.getAllBooks();

            assertEquals(1, result.size());
            assertEquals("Clean Code", result.get(0).getTitle());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 3. GET BOOK BY ID
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("getBookById()")
    class GetBookByIdTests {

        @Test
        @DisplayName("Success - returns book when id exists")
        void getBookById_success() {
            Book book = sampleBook();
            when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

            Book result = bookService.getBookById(1L);

            assertNotNull(result);
            assertEquals(1L, result.getId());
            assertEquals("Clean Code", result.getTitle());
            assertEquals("Robert C. Martin", result.getAuthor());
            assertEquals(499.0, result.getPrice());
        }

        @Test
        @DisplayName("Fail - throws ResourceNotFoundException when id not found")
        void getBookById_notFound() {
            when(bookRepository.findById(99L)).thenReturn(Optional.empty());

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> bookService.getBookById(99L));

            assertEquals("Book not found with id: 99", ex.getMessage());
        }

        @Test
        @DisplayName("Fail - throws ResourceNotFoundException for any non-existent id")
        void getBookById_notFound_differentId() {
            when(bookRepository.findById(500L)).thenReturn(Optional.empty());

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> bookService.getBookById(500L));

            assertTrue(ex.getMessage().contains("500"));
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 4. UPDATE BOOK
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("updateBook()")
    class UpdateBookTests {

        @Test
        @DisplayName("Success - all fields are updated and saved")
        void updateBook_success() {
            Book existing = sampleBook(); // id=1, title=Clean Code

            Book updateRequest = Book.builder()
                    .title("Clean Code 2nd Ed")
                    .author("Robert C. Martin")
                    .category("Software Engineering")
                    .price(599.0)
                    .stock(20)
                    .build();

            Book savedBook = Book.builder()
                    .id(1L)
                    .title("Clean Code 2nd Ed")
                    .author("Robert C. Martin")
                    .category("Software Engineering")
                    .price(599.0)
                    .stock(20)
                    .build();

            when(bookRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(bookRepository.save(existing)).thenReturn(savedBook);

            Book result = bookService.updateBook(1L, updateRequest);

            assertNotNull(result);
            assertEquals("Clean Code 2nd Ed", result.getTitle());
            assertEquals("Robert C. Martin", result.getAuthor());
            assertEquals("Software Engineering", result.getCategory());
            assertEquals(599.0, result.getPrice());
            assertEquals(20, result.getStock());

            verify(bookRepository).save(existing);
        }

        @Test
        @DisplayName("Success - only updated fields are changed on the existing entity")
        void updateBook_updatesExistingEntity() {
            Book existing = sampleBook(); // title=Clean Code, price=499.0

            Book updateRequest = Book.builder()
                    .title("Updated Title")
                    .author("New Author")
                    .category("New Category")
                    .price(299.0)
                    .stock(5)
                    .build();

            when(bookRepository.findById(1L)).thenReturn(Optional.of(existing));
            when(bookRepository.save(existing)).thenReturn(existing);

            bookService.updateBook(1L, updateRequest);

            // Verify the existing object was mutated before save
            assertEquals("Updated Title", existing.getTitle());
            assertEquals("New Author", existing.getAuthor());
            assertEquals("New Category", existing.getCategory());
            assertEquals(299.0, existing.getPrice());
            assertEquals(5, existing.getStock());
        }

        @Test
        @DisplayName("Fail - throws ResourceNotFoundException when book id not found")
        void updateBook_notFound() {
            when(bookRepository.findById(99L)).thenReturn(Optional.empty());

            Book updateRequest = sampleBook();

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> bookService.updateBook(99L, updateRequest));

            assertEquals("Book not found with id: 99", ex.getMessage());
            verify(bookRepository, never()).save(any());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 5. DELETE BOOK
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("deleteBook()")
    class DeleteBookTests {

        @Test
        @DisplayName("Success - deleteById is called with correct id")
        void deleteBook_success() {
            doNothing().when(bookRepository).deleteById(1L);

            assertDoesNotThrow(() -> bookService.deleteBook(1L));

            verify(bookRepository, times(1)).deleteById(1L);
        }

        @Test
        @DisplayName("Success - deleteById called with different id")
        void deleteBook_differentId() {
            doNothing().when(bookRepository).deleteById(42L);

            assertDoesNotThrow(() -> bookService.deleteBook(42L));

            verify(bookRepository).deleteById(42L);
        }

        @Test
        @DisplayName("Success - delete is never called with a different id")
        void deleteBook_correctIdUsed() {
            doNothing().when(bookRepository).deleteById(5L);

            bookService.deleteBook(5L);

            verify(bookRepository, never()).deleteById(1L);
            verify(bookRepository, times(1)).deleteById(5L);
        }
    }
}