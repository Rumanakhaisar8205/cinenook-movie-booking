package com.cinenook.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Entity
@Table(name="movie_shows", uniqueConstraints=@UniqueConstraint(columnNames={"theatre_id","screen_name","starts_at"}))
public class MovieShow {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="movie_id") private Movie movie;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="theatre_id") private Theatre theatre;
    @Column(name="screen_name",nullable=false,length=40) private String screen;
    @Column(name="starts_at",nullable=false) private LocalDateTime startsAt;
    @Column(nullable=false,precision=10,scale=2) private BigDecimal basePrice;
    protected MovieShow(){}
    public MovieShow(Movie movie,Theatre theatre,String screen,LocalDateTime startsAt,BigDecimal basePrice){
        this.movie=movie;this.theatre=theatre;this.screen=screen;this.startsAt=startsAt;this.basePrice=basePrice;
    }
    public Long getId(){return id;} public Movie getMovie(){return movie;} public Theatre getTheatre(){return theatre;}
    public String getScreen(){return screen;} public LocalDateTime getStartsAt(){return startsAt;} public BigDecimal getBasePrice(){return basePrice;}
}
