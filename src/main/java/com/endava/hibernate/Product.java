package com.endava.hibernate;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@Table(name = "products", schema = "public")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "price")
    private BigDecimal price;

    @ManyToOne
    @JoinColumn(name = "owner_id")
    private UserAccount ownerId;

    public Product() {}
    public Product(String name, BigDecimal price, UserAccount owner) {
        this.name = name;
        this.price = price;
        this.ownerId = owner;
    }
}
