package com.cinenook.domain;

import jakarta.persistence.*;

@Entity
@Table(name="accounts")
public class Account {
    public enum Role { CUSTOMER, ADMIN }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=80) private String name;
    @Column(nullable=false,unique=true,length=160) private String email;
    @Column(nullable=false) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Role role;
    protected Account() {}
    public Account(String name,String email,String passwordHash,Role role) {
        this.name=name;this.email=email;this.passwordHash=passwordHash;this.role=role;
    }
    public Long getId(){return id;} public String getName(){return name;}
    public String getEmail(){return email;} public String getPasswordHash(){return passwordHash;}
    public Role getRole(){return role;}
}
