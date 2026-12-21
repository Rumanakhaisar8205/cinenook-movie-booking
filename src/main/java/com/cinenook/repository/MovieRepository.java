package com.cinenook.repository;
import com.cinenook.domain.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MovieRepository extends JpaRepository<Movie,Long>{
    List<Movie> findByActiveTrueOrderByIdAsc();
    List<Movie> findAllByOrderByIdAsc();
}
