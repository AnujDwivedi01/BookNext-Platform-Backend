package com.booknext.cart;

import com.booknext.cart.dto.CartDTO;
import com.booknext.cart.entity.Cart;
import com.booknext.cart.entity.CartItem;
import com.booknext.cart.exception.ResourceNotFoundException;
import com.booknext.cart.repository.CartItemRepository;
import com.booknext.cart.repository.CartRepository;
import com.booknext.cart.service.impl.CartServiceImpl;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CartServiceImpl - Unit Tests")
class CartServiceImplTest {

    // ── System Under Test ─────────────────────────────────────────────────────
    @InjectMocks
    private CartServiceImpl cartService;

    // ── Mocks ─────────────────────────────────────────────────────────────────
    @Mock
    private CartRepository cartRepository;
    @Mock
    private CartItemRepository cartItemRepository;

    // ── Reusable test data ────────────────────────────────────────────────────

    private Cart emptyCart(Long userId) {
        return Cart.builder()
                .cartId(10L)
                .userId(userId)
                .totalPrice(0.0)
                .items(new ArrayList<>())
                .build();
    }

    private CartItem cartItem(Long itemId, Long bookId, String title, Double price, Integer qty, Cart cart) {
        return CartItem.builder()
                .itemId(itemId)
                .bookId(bookId)
                .bookTitle(title)
                .bookAuthor("Some Author")
                .price(price)
                .quantity(qty)
                .cart(cart)
                .build();
    }

    private CartDTO.AddItemRequest addItemRequest(Long bookId, String title, Double price, Integer qty) {
        return CartDTO.AddItemRequest.builder()
                .bookId(bookId)
                .bookTitle(title)
                .bookAuthor("Some Author")
                .price(price)
                .quantity(qty)
                .build();
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 1. GET CART BY USER
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("getCartByUser()")
    class GetCartByUserTests {

        @Test
        @DisplayName("Success - returns existing cart for user")
        void getCartByUser_existingCart() {
            Cart cart = emptyCart(1L);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

            CartDTO.CartResponse result = cartService.getCartByUser(1L);

            assertNotNull(result);
            assertEquals(10L, result.getCartId());
            assertEquals(1L, result.getUserId());
            assertEquals(0.0, result.getTotalPrice());
            assertEquals(0, result.getTotalItems());
            assertTrue(result.getItems().isEmpty());
        }

        @Test
        @DisplayName("Success - creates new cart when user has no cart")
        void getCartByUser_createsNewCart() {
            Cart newCart = emptyCart(2L);

            when(cartRepository.findByUserId(2L)).thenReturn(Optional.empty());
            when(cartRepository.save(any(Cart.class))).thenReturn(newCart);

            CartDTO.CartResponse result = cartService.getCartByUser(2L);

            assertNotNull(result);
            assertEquals(2L, result.getUserId());
            assertEquals(0.0, result.getTotalPrice());
            verify(cartRepository).save(any(Cart.class));
        }

        @Test
        @DisplayName("Success - returns cart with items and correct totalPrice")
        void getCartByUser_cartWithItems() {
            Cart cart = emptyCart(1L);
            CartItem item = cartItem(1L, 101L, "Clean Code", 499.0, 2, cart);
            cart.getItems().add(item);
            cart.setTotalPrice(998.0);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

            CartDTO.CartResponse result = cartService.getCartByUser(1L);

            assertEquals(1, result.getTotalItems());
            assertEquals(998.0, result.getTotalPrice());
            assertEquals("Clean Code", result.getItems().get(0).getBookTitle());
            assertEquals(998.0, result.getItems().get(0).getSubtotal());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 2. ADD ITEM
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("addItem()")
    class AddItemTests {

        @Test
        @DisplayName("Success - adds new item to empty cart")
        void addItem_newItem() {
            Cart cart = emptyCart(1L);
            CartDTO.AddItemRequest req = addItemRequest(101L, "Clean Code", 499.0, 1);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
            when(cartItemRepository.findByCart_CartIdAndBookId(10L, 101L))
                    .thenReturn(Optional.empty());
            when(cartRepository.save(cart)).thenReturn(cart);

            CartDTO.CartResponse result = cartService.addItem(1L, req);

            assertNotNull(result);
            assertEquals(1, result.getTotalItems());
            assertEquals(499.0, result.getTotalPrice());
            assertEquals("Clean Code", result.getItems().get(0).getBookTitle());
        }

        @Test
        @DisplayName("Success - increases quantity when same book already in cart")
        void addItem_existingBook_increasesQuantity() {
            Cart cart = emptyCart(1L);
            CartItem existing = cartItem(1L, 101L, "Clean Code", 499.0, 1, cart);
            cart.getItems().add(existing);
            cart.setTotalPrice(499.0);

            CartDTO.AddItemRequest req = addItemRequest(101L, "Clean Code", 499.0, 2);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
            when(cartItemRepository.findByCart_CartIdAndBookId(10L, 101L))
                    .thenReturn(Optional.of(existing));
            when(cartItemRepository.save(existing)).thenReturn(existing);
            when(cartRepository.save(cart)).thenReturn(cart);

            CartDTO.CartResponse result = cartService.addItem(1L, req);

            // quantity should now be 1 + 2 = 3
            assertEquals(3, result.getItems().get(0).getQuantity());
            assertEquals(1497.0, result.getTotalPrice());
            verify(cartItemRepository).save(existing);
        }

        @Test
        @DisplayName("Success - adds second different book to cart")
        void addItem_secondBook() {
            Cart cart = emptyCart(1L);
            CartItem existing = cartItem(1L, 101L, "Clean Code", 499.0, 1, cart);
            cart.getItems().add(existing);
            cart.setTotalPrice(499.0);

            CartDTO.AddItemRequest req = addItemRequest(202L, "Effective Java", 599.0, 1);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
            when(cartItemRepository.findByCart_CartIdAndBookId(10L, 202L))
                    .thenReturn(Optional.empty());
            when(cartRepository.save(cart)).thenReturn(cart);

            CartDTO.CartResponse result = cartService.addItem(1L, req);

            assertEquals(2, result.getTotalItems());
            assertEquals(1098.0, result.getTotalPrice());
        }

        @Test
        @DisplayName("Success - creates cart when user has none, then adds item")
        void addItem_createsCartIfNotExists() {
            Cart newCart = emptyCart(5L);
            CartDTO.AddItemRequest req = addItemRequest(101L, "Clean Code", 499.0, 1);

            when(cartRepository.findByUserId(5L)).thenReturn(Optional.empty());
            when(cartRepository.save(any(Cart.class))).thenReturn(newCart);
            when(cartItemRepository.findByCart_CartIdAndBookId(10L, 101L))
                    .thenReturn(Optional.empty());

            cartService.addItem(5L, req);

            // save is called twice: once to create the cart, once to save with item
            verify(cartRepository, times(2)).save(any(Cart.class));
        }

        @Test
        @DisplayName("Success - totalPrice is recalculated correctly after add")
        void addItem_totalPriceRecalculated() {
            Cart cart = emptyCart(1L);
            CartDTO.AddItemRequest req = addItemRequest(101L, "Java Book", 300.0, 3);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
            when(cartItemRepository.findByCart_CartIdAndBookId(10L, 101L))
                    .thenReturn(Optional.empty());
            when(cartRepository.save(cart)).thenReturn(cart);

            CartDTO.CartResponse result = cartService.addItem(1L, req);

            // 300.0 * 3 = 900.0
            assertEquals(900.0, result.getTotalPrice());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 3. REMOVE ITEM
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("removeItem()")
    class RemoveItemTests {

        @Test
        @DisplayName("Success - removes item and recalculates total")
        void removeItem_success() {
            Cart cart = emptyCart(1L);
            CartItem item = cartItem(1L, 101L, "Clean Code", 499.0, 2, cart);
            cart.getItems().add(item);
            cart.setTotalPrice(998.0);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);

            CartDTO.CartResponse result = cartService.removeItem(1L, 1L);

            assertEquals(0, result.getTotalItems());
            assertEquals(0.0, result.getTotalPrice());
        }

        @Test
        @DisplayName("Success - removes one item and leaves the other intact")
        void removeItem_oneOfTwo() {
            Cart cart = emptyCart(1L);
            CartItem item1 = cartItem(1L, 101L, "Clean Code", 499.0, 1, cart);
            CartItem item2 = cartItem(2L, 202L, "Effective Java", 599.0, 1, cart);
            cart.getItems().add(item1);
            cart.getItems().add(item2);
            cart.setTotalPrice(1098.0);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);

            CartDTO.CartResponse result = cartService.removeItem(1L, 1L);

            assertEquals(1, result.getTotalItems());
            assertEquals(599.0, result.getTotalPrice());
        }

        @Test
        @DisplayName("Fail - throws ResourceNotFoundException when itemId not in cart")
        void removeItem_itemNotFound() {
            Cart cart = emptyCart(1L);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> cartService.removeItem(1L, 99L));

            assertEquals("Cart item not found with id: 99", ex.getMessage());
            verify(cartRepository, never()).save(any());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 4. UPDATE QUANTITY
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("updateQuantity()")
    class UpdateQuantityTests {

        @Test
        @DisplayName("Success - quantity updated and totalPrice recalculated")
        void updateQuantity_success() {
            Cart cart = emptyCart(1L);
            CartItem item = cartItem(1L, 101L, "Clean Code", 499.0, 1, cart);
            cart.getItems().add(item);
            cart.setTotalPrice(499.0);

            CartDTO.UpdateQuantityRequest req = new CartDTO.UpdateQuantityRequest(3);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);

            CartDTO.CartResponse result = cartService.updateQuantity(1L, 1L, req);

            assertEquals(3, result.getItems().get(0).getQuantity());
            assertEquals(1497.0, result.getTotalPrice());
            assertEquals(1497.0, result.getItems().get(0).getSubtotal());
        }

        @Test
        @DisplayName("Success - quantity reduced to 1")
        void updateQuantity_reducedToOne() {
            Cart cart = emptyCart(1L);
            CartItem item = cartItem(1L, 101L, "Clean Code", 499.0, 5, cart);
            cart.getItems().add(item);
            cart.setTotalPrice(2495.0);

            CartDTO.UpdateQuantityRequest req = new CartDTO.UpdateQuantityRequest(1);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);

            CartDTO.CartResponse result = cartService.updateQuantity(1L, 1L, req);

            assertEquals(1, result.getItems().get(0).getQuantity());
            assertEquals(499.0, result.getTotalPrice());
        }

        @Test
        @DisplayName("Fail - throws ResourceNotFoundException when itemId not in cart")
        void updateQuantity_itemNotFound() {
            Cart cart = emptyCart(1L);

            CartDTO.UpdateQuantityRequest req = new CartDTO.UpdateQuantityRequest(2);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> cartService.updateQuantity(1L, 99L, req));

            assertEquals("Cart item not found with id: 99", ex.getMessage());
            verify(cartRepository, never()).save(any());
        }

        @Test
        @DisplayName("Fail - throws ResourceNotFoundException for wrong itemId with multiple items")
        void updateQuantity_wrongItemId_multipleItems() {
            Cart cart = emptyCart(1L);
            CartItem item1 = cartItem(1L, 101L, "Clean Code", 499.0, 1, cart);
            CartItem item2 = cartItem(2L, 202L, "Effective Java", 599.0, 1, cart);
            cart.getItems().add(item1);
            cart.getItems().add(item2);

            CartDTO.UpdateQuantityRequest req = new CartDTO.UpdateQuantityRequest(3);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

            ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                    () -> cartService.updateQuantity(1L, 99L, req));

            assertTrue(ex.getMessage().contains("99"));
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 5. CLEAR CART
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("clearCart()")
    class ClearCartTests {

        @Test
        @DisplayName("Success - all items removed and totalPrice set to 0")
        void clearCart_withItems() {
            Cart cart = emptyCart(1L);
            CartItem item1 = cartItem(1L, 101L, "Clean Code", 499.0, 2, cart);
            CartItem item2 = cartItem(2L, 202L, "Effective Java", 599.0, 1, cart);
            cart.getItems().add(item1);
            cart.getItems().add(item2);
            cart.setTotalPrice(1597.0);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);

            CartDTO.CartResponse result = cartService.clearCart(1L);

            assertEquals(0, result.getTotalItems());
            assertEquals(0.0, result.getTotalPrice());
            assertTrue(result.getItems().isEmpty());
        }

        @Test
        @DisplayName("Success - clearing already empty cart returns empty cart")
        void clearCart_alreadyEmpty() {
            Cart cart = emptyCart(1L);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
            when(cartRepository.save(cart)).thenReturn(cart);

            CartDTO.CartResponse result = cartService.clearCart(1L);

            assertEquals(0, result.getTotalItems());
            assertEquals(0.0, result.getTotalPrice());
            verify(cartRepository).save(cart);
        }

        @Test
        @DisplayName("Success - creates cart if not exists then clears it")
        void clearCart_createsCartIfNotExists() {
            Cart newCart = emptyCart(7L);

            when(cartRepository.findByUserId(7L)).thenReturn(Optional.empty());
            when(cartRepository.save(any(Cart.class))).thenReturn(newCart);

            CartDTO.CartResponse result = cartService.clearCart(7L);

            assertEquals(0, result.getTotalItems());
            assertEquals(0.0, result.getTotalPrice());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 6. GET ALL CARTS
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("getAllCarts()")
    class GetAllCartsTests {

        @Test
        @DisplayName("Success - returns list of all carts")
        void getAllCarts_returnsList() {
            Cart cart1 = emptyCart(1L);
            Cart cart2 = emptyCart(2L);
            cart2.setTotalPrice(999.0);

            when(cartRepository.findAll()).thenReturn(List.of(cart1, cart2));

            List<CartDTO.CartResponse> result = cartService.getAllCarts();

            assertNotNull(result);
            assertEquals(2, result.size());
            assertEquals(1L, result.get(0).getUserId());
            assertEquals(2L, result.get(1).getUserId());
        }

        @Test
        @DisplayName("Success - returns empty list when no carts exist")
        void getAllCarts_emptyList() {
            when(cartRepository.findAll()).thenReturn(Collections.emptyList());

            List<CartDTO.CartResponse> result = cartService.getAllCarts();

            assertNotNull(result);
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Success - returns single cart in list")
        void getAllCarts_singleCart() {
            Cart cart = emptyCart(1L);
            CartItem item = cartItem(1L, 101L, "Clean Code", 499.0, 1, cart);
            cart.getItems().add(item);
            cart.setTotalPrice(499.0);

            when(cartRepository.findAll()).thenReturn(List.of(cart));

            List<CartDTO.CartResponse> result = cartService.getAllCarts();

            assertEquals(1, result.size());
            assertEquals(499.0, result.get(0).getTotalPrice());
            assertEquals(1, result.get(0).getTotalItems());
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    // 7. MAPPER - CartResponse correctness
    // ═════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("mapToResponse() - CartResponse field mapping")
    class MapToResponseTests {

        @Test
        @DisplayName("Success - subtotal is price * quantity per item")
        void mapToResponse_subtotalCalculated() {
            Cart cart = emptyCart(1L);
            CartItem item = cartItem(1L, 101L, "Clean Code", 250.0, 4, cart);
            cart.getItems().add(item);
            cart.setTotalPrice(1000.0);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

            CartDTO.CartResponse result = cartService.getCartByUser(1L);

            CartDTO.CartItemResponse itemResponse = result.getItems().get(0);
            assertEquals(250.0, itemResponse.getPrice());
            assertEquals(4, itemResponse.getQuantity());
            assertEquals(1000.0, itemResponse.getSubtotal());
        }

        @Test
        @DisplayName("Success - totalItems matches actual item count")
        void mapToResponse_totalItemsCount() {
            Cart cart = emptyCart(1L);
            cart.getItems().add(cartItem(1L, 101L, "Book A", 100.0, 1, cart));
            cart.getItems().add(cartItem(2L, 202L, "Book B", 200.0, 2, cart));
            cart.getItems().add(cartItem(3L, 303L, "Book C", 300.0, 1, cart));
            cart.setTotalPrice(800.0);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

            CartDTO.CartResponse result = cartService.getCartByUser(1L);

            assertEquals(3, result.getTotalItems());
        }

        @Test
        @DisplayName("Success - all CartItemResponse fields are mapped correctly")
        void mapToResponse_allFieldsMapped() {
            Cart cart = emptyCart(1L);
            CartItem item = CartItem.builder()
                    .itemId(5L)
                    .bookId(201L)
                    .bookTitle("Design Patterns")
                    .bookAuthor("Gang of Four")
                    .price(799.0)
                    .quantity(2)
                    .cart(cart)
                    .build();
            cart.getItems().add(item);
            cart.setTotalPrice(1598.0);

            when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));

            CartDTO.CartResponse result = cartService.getCartByUser(1L);

            CartDTO.CartItemResponse r = result.getItems().get(0);
            assertEquals(5L, r.getItemId());
            assertEquals(201L, r.getBookId());
            assertEquals("Design Patterns", r.getBookTitle());
            assertEquals("Gang of Four", r.getBookAuthor());
            assertEquals(799.0, r.getPrice());
            assertEquals(2, r.getQuantity());
            assertEquals(1598.0, r.getSubtotal());
        }
    }
}