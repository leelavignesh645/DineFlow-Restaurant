package com.dineflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.io.Serializable;
import java.math.BigDecimal;

@Entity
@Getter @Setter @NoArgsConstructor
public class Food implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    @Column(length = 500)
    private String description;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;
    private String imageUrl;
    private boolean veg;
    private boolean available = true;
    private int prepTimeMinutes = 15;
    /** Kept up to date by ReviewService. */
    private double avgRating;
    private int reviewCount;
    @ManyToOne(optional = false)
    @JoinColumn(name = "category_id")
    private Category category;
}
