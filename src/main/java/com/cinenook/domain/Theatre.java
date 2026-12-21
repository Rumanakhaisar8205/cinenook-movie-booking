package com.cinenook.domain;
import jakarta.persistence.*;
@Entity
@Table(name="theatres")
public class Theatre {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=100) private String name;
    @Column(nullable=false,length=100) private String location;
    protected Theatre(){}
    public Theatre(String name,String location){this.name=name;this.location=location;}
    public Long getId(){return id;} public String getName(){return name;} public String getLocation(){return location;}
}
