package com.cinenook.service;
import com.cinenook.domain.*;
import com.cinenook.repository.*;
import com.cinenook.web.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class CatalogService {
    private final MovieRepository movies;private final TheatreRepository theatres;private final ShowRepository shows;
    private final SeatRepository seats;private final PricingService pricing;
    public CatalogService(MovieRepository movies,TheatreRepository theatres,ShowRepository shows,SeatRepository seats,PricingService pricing){
        this.movies=movies;this.theatres=theatres;this.shows=shows;this.seats=seats;this.pricing=pricing;
    }
    @Transactional(readOnly=true)
    public List<Dto.MovieView> movies(){return movies.findByActiveTrueOrderByIdAsc().stream().map(Dto.MovieView::from).toList();}
    @Transactional(readOnly=true)
    public List<Dto.TheatreView> theatres(){return theatres.findAll().stream().map(Dto.TheatreView::from).toList();}
    @Transactional(readOnly=true)
    public List<Dto.ShowView> shows(Long movieId){
        Movie movie=movies.findById(movieId).filter(Movie::isActive).orElseThrow(()->ApiException.missing("Movie not found."));
        return shows.findByMovieIdAndStartsAtAfterOrderByStartsAtAsc(movie.getId(),ClockUtil.now()).stream().map(this::view).toList();
    }
    @Transactional(readOnly=true)
    public Dto.SeatMap seats(Long showId){
        var show=shows.findById(showId).orElseThrow(()->ApiException.missing("Show not found."));
        if(!show.getMovie().isActive() || !show.getStartsAt().isAfter(ClockUtil.now()))throw ApiException.conflict("This show is no longer available.");
        var seatViews=seats.findByShowIdOrderByIdAsc(showId).stream()
                .map(s->new Dto.SeatView(s.getId(),s.getNumber(),s.getCategory().name(),s.getStatus().name(),pricing.price(s))).toList();
        return new Dto.SeatMap(view(show),seatViews);
    }
    Dto.ShowView view(MovieShow s){
        return new Dto.ShowView(s.getId(),Dto.MovieView.from(s.getMovie()),Dto.TheatreView.from(s.getTheatre()),s.getScreen(),
            s.getStartsAt(),s.getBasePrice(),seats.countByShowIdAndStatus(s.getId(),Seat.Status.AVAILABLE));
    }
}
