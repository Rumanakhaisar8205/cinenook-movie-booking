package com.cinenook.web;

import com.cinenook.domain.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class Dto {
    private Dto(){}
    public record Register(@NotBlank @Size(max=80) String name,@NotBlank @Email @Size(max=160) String email,
                           @NotBlank @Size(min=8,max=72) String password){}
    public record Login(@NotBlank @Email @Size(max=160) String email,@NotBlank @Size(max=72) String password){}
    public record Profile(Long id,String name,String email,String role){
        public static Profile from(Account a){return new Profile(a.getId(),a.getName(),a.getEmail(),a.getRole().name());}
    }
    public record Auth(String token,Profile user){}
    public record MovieInput(@NotBlank @Size(max=100) String title,@NotBlank @Size(max=50) String genre,
            @Min(1) @Max(500) int duration,@NotBlank @Size(max=40) String language,@NotBlank @Size(max=10) String certificate,
            @NotBlank @Size(max=700) String description,@NotBlank @Pattern(regexp="orbit|neon|forest|dunes|default") String artwork){}
    public record MovieView(Long id,String title,String genre,int duration,String language,String certificate,String description,String artwork,boolean active){
        public static MovieView from(Movie m){return new MovieView(m.getId(),m.getTitle(),m.getGenre(),m.getDuration(),m.getLanguage(),m.getCertificate(),m.getDescription(),m.getArtwork(),m.isActive());}
    }
    public record TheatreView(Long id,String name,String location){
        public static TheatreView from(Theatre t){return new TheatreView(t.getId(),t.getName(),t.getLocation());}
    }
    public record ShowInput(@NotNull Long movieId,@NotNull Long theatreId,@NotBlank @Size(max=40) String screen,
                           @NotNull LocalDateTime startsAt,@NotNull @DecimalMin("1.00") @DecimalMax("10000.00") @Digits(integer=5,fraction=2) BigDecimal basePrice){}
    public record ShowView(Long id,MovieView movie,TheatreView theatre,String screen,LocalDateTime startsAt,BigDecimal basePrice,long available){}
    public record SeatView(Long id,String number,String category,String status,BigDecimal price){}
    public record SeatMap(ShowView show,List<SeatView> seats){}
    public record BookingInput(@NotNull Long showId,@NotEmpty @Size(max=8) List<@NotNull @Positive Long> seatIds,
                               @NotBlank @Pattern(regexp="DEMO") String paymentMethod){}
    public record BookingView(String reference,MovieView movie,TheatreView theatre,String screen,LocalDateTime startsAt,
                              Instant bookedAt,List<String> seats,BigDecimal total,String status,String paymentStatus,String transactionId){
        public static BookingView from(Booking b){
            var s=b.getShow();return new BookingView(b.getReference(),MovieView.from(s.getMovie()),TheatreView.from(s.getTheatre()),s.getScreen(),s.getStartsAt(),
            b.getBookedAt(),b.getDetails().stream().map(d->d.getSeat().getNumber()).toList(),b.getTotal(),b.getStatus().name(),
            b.getPayment().getStatus().name(),b.getPayment().getTransactionId());
        }
    }
}
