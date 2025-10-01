package com.endava.hibernate;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Getter
@Setter
@Table(name = "users", schema = "public")
public class UserAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name= "username")
    private String username;

    @Column(name = "email")
    private String email;

    @OneToMany(mappedBy = "ownerId")
    private List<Product> productList;

    public UserAccount() {}
    public UserAccount(String username, String email) {
        this.username = username;
        this.email = email;
    }

}
