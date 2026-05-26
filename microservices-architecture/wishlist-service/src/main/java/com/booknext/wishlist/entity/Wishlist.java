package com.booknext.wishlist.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "wishlists")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Wishlist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer wishlistId;

    /** Each customer has exactly one wishlist */
    @Column(nullable = false, unique = true)
    private Integer userId;

    @Column(nullable = false)
    private LocalDate createdAt;

    /**
     * The books saved in this wishlist.
     * CascadeType.ALL + orphanRemoval ensures items are auto-deleted
     * when removed from the list or when the wishlist itself is deleted.
     */
    @OneToMany(mappedBy = "wishlist", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<WishlistItem> items = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDate.now();
    }
}