package com.cinenook.domain;

import jakarta.persistence.*;

@Entity
@Table(name="movies")
public class Movie {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=100) private String title;
    @Column(nullable=false,length=50) private String genre;
    @Column(nullable=false) private int duration;
    @Column(nullable=false,length=40) private String language;
    @Column(nullable=false,length=10) private String certificate;
    @Column(nullable=false,length=700) private String description;
    @Column(nullable=false,length=40) private String artwork;
    @Column(nullable=false) private boolean active=true;
    protected Movie(){}
    public Movie(String title,String genre,int duration,String language,String certificate,String description,String artwork){
        update(title,genre,duration,language,certificate,description,artwork);
    }
    public void update(String title,String genre,int duration,String language,String certificate,String description,String artwork){
        this.title=title;this.genre=genre;this.duration=duration;this.language=language;this.certificate=certificate;
        this.description=description;this.artwork=artwork;
    }
    public void archive(){active=false;}
    public Long getId(){return id;} public String getTitle(){return title;} public String getGenre(){return genre;}
    public int getDuration(){return duration;} public String getLanguage(){return language;}
    public String getCertificate(){return certificate;} public String getDescription(){return description;}
    public String getArtwork(){return artwork;} public boolean isActive(){return active;}
}
