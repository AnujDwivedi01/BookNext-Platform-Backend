package com.booknext.wishlist.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "wishlist_items",
    uniqueConstraints = @UniqueConstraint(columnNames = {"wishlist_id", "book_id"})
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WishlistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer itemId;

    /** The book referenced by this wishlist entry */
    @Column(nullable = false)
    private Integer bookId;

    @Column(nullable = false, length = 300)
    private String bookTitle;

    @Column(nullable = false)
    private Double bookPrice;

    /** Cover image URL — shown in the wishlist UI card */
    @Column(length = 500)
    private String coverImageUrl;

    /** Author name for display */
    @Column(length = 200)
    private String author;

    /** Many items belong to one wishlist */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wishlist_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Wishlist wishlist;
}