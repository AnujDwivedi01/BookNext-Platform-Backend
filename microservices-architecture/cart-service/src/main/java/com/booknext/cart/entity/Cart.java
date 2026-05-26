package com.booknext.cart.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cart")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long cartId;

    // Each cart belongs to one user (we store userId from JWT)
    @Column(nullable = false, unique = true)
    private Long userId;

    // Total computed price — updated on every add/remove/update
    @Builder.Default
    private Double totalPrice = 0.0;

    // One Cart has many CartItems — cascade delete so items go with the cart
    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<CartItem> items = new ArrayList<>();
}