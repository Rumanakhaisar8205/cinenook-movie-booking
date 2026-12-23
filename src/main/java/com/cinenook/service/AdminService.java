package com.cinenook.service;
import com.cinenook.domain.*;
import com.cinenook.repository.*;
import com.cinenook.web.*;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Service
public class AdminService {
    private final MovieRepository movies;private final TheatreRepository theatres;private final ShowRepository shows;
    private final JdbcTemplate jdbc;private final CatalogService catalog;
    public AdminService(MovieRepository movies,TheatreRepository theatres,ShowRepository shows,JdbcTemplate jdbc,CatalogService catalog){
        this.movies=movies;this.theatres=theatres;this.shows=shows;this.jdbc=jdbc;this.catalog=catalog;
    }
    @Transactional(readOnly=true)
    public List<Dto.MovieView> allMovies(){return movies.findAllByOrderByIdAsc().stream().map(Dto.MovieView::from).toList();}
    @Transactional
    public Dto.MovieView add(Dto.MovieInput i){return Dto.MovieView.from(movies.save(new Movie(i.title(),i.genre(),i.duration(),i.language(),i.certificate(),i.description(),i.artwork())));}
    @Transactional
    public Dto.MovieView edit(Long id,Dto.MovieInput i){
        Movie m=movies.findById(id).orElseThrow(()->ApiException.missing("Movie not found."));
        m.update(i.title(),i.genre(),i.duration(),i.language(),i.certificate(),i.description(),i.artwork());return Dto.MovieView.from(m);
    }
    @Transactional
    public void archive(Long id){movies.findById(id).orElseThrow(()->ApiException.missing("Movie not found.")).archive();}
    @Transactional
    public Dto.ShowView schedule(Dto.ShowInput i){
        if(!i.startsAt().isAfter(ClockUtil.now()))throw ApiException.bad("Choose a future show time (IST).");
        Movie m=movies.findById(i.movieId()).filter(Movie::isActive).orElseThrow(()->ApiException.missing("Active movie not found."));
        Theatre t=theatres.lockById(i.theatreId()).orElseThrow(()->ApiException.missing("Theatre not found."));
        String screen=i.screen().trim();
        // Duration and a 15-minute turnover buffer prevent overlapping shows on this screen.
        LocalDateTime start=i.startsAt(),end=start.plusMinutes(m.getDuration()+15L);
        for(var other:shows.findByTheatreIdAndScreenAndStartsAtBetween(t.getId(),screen,start.minusDays(1),end)){
            if(other.getStartsAt().isBefore(end) && other.getStartsAt().plusMinutes(other.getMovie().getDuration()+15L).isAfter(start))
                throw ApiException.conflict("This screen already has a show at that time.");
        }
        return catalog.view(createShow(m,t,screen,start,i.basePrice()));
    }
    @Transactional
    public MovieShow createShow(Movie m,Theatre t,String screen,LocalDateTime time,BigDecimal price){
        MovieShow show=shows.save(new MovieShow(m,t,screen,time,price));
        // IDENTITY inserts through JPA require a database round trip per seat.
        // Batch the same 84 rows on the transaction-bound JDBC connection instead.
        var list=new ArrayList<Object[]>();
        for(char row='A';row<='G';row++){
            for(int col=1;col<=12;col++){
                var category=row>='F'?Seat.Category.PREMIUM:Seat.Category.STANDARD;
                list.add(new Object[]{show.getId(),""+row+col,category.name(),Seat.Status.AVAILABLE.name()});
            }
        }
        jdbc.batchUpdate("INSERT INTO seats (show_id, seat_number, category, status) VALUES (?, ?, ?, ?)",list);
        return show;
    }
}
