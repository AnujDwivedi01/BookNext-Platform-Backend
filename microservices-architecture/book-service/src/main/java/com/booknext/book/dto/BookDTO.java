package com.booknext.book.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookDTO {

    private Long id;
    private String title;
    private String author;
    private String category;
    private Double price;
    private Integer stock;
}