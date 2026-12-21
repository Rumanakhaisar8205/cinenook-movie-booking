package com.cinenook.domain;
import jakarta.persistence.*;
@Entity
@Table(name="seats",uniqueConstraints=@UniqueConstraint(columnNames={"show_id","seat_number"}))
public class Seat {
    public enum Category { STANDARD, PREMIUM }
    public enum Status { AVAILABLE, BOOKED }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="show_id") private MovieShow show;
    @Column(name="seat_number",nullable=false,length=6) private String number;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Category category;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Status status=Status.AVAILABLE;
    protected Seat(){}
    public Seat(MovieShow show,String number,Category category){this.show=show;this.number=number;this.category=category;}
    public void reserve(){if(status!=Status.AVAILABLE)throw new IllegalStateException("Seat already booked");status=Status.BOOKED;}
    public void release(){if(status!=Status.BOOKED)throw new IllegalStateException("Seat is not booked");status=Status.AVAILABLE;}
    public Long getId(){return id;} public MovieShow getShow(){return show;} public String getNumber(){return number;}
    public Category getCategory(){return category;} public Status getStatus(){return status;}
}
