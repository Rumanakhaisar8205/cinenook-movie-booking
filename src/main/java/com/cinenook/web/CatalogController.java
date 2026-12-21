package com.cinenook.web;
import com.cinenook.service.CatalogService;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.http.ResponseEntity;
@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService catalog;
    private final ApplicationAvailability availability;
    public CatalogController(CatalogService catalog,ApplicationAvailability availability){this.catalog=catalog;this.availability=availability;}
    @GetMapping("/health") public ResponseEntity<Map<String,String>> health(){
        if(availability.getReadinessState()!=ReadinessState.ACCEPTING_TRAFFIC)
            return ResponseEntity.status(503).body(Map.of("status","STARTING","message","The cinema is preparing its catalogue."));
        return ResponseEntity.ok(Map.of("status","UP"));
    }
    @GetMapping("/movies") public List<Dto.MovieView> movies(){return catalog.movies();}
    @GetMapping("/theatres") public List<Dto.TheatreView> theatres(){return catalog.theatres();}
    @GetMapping("/movies/{id}/shows") public List<Dto.ShowView> shows(@PathVariable Long id){return catalog.shows(id);}
    @GetMapping("/shows/{id}/seats") public Dto.SeatMap seats(@PathVariable Long id){return catalog.seats(id);}
}
