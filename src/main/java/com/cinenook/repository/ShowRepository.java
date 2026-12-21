package com.cinenook.repository;
import com.cinenook.domain.MovieShow;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;
public interface ShowRepository extends JpaRepository<MovieShow,Long>{
    List<MovieShow> findByMovieIdAndStartsAtAfterOrderByStartsAtAsc(Long movieId,LocalDateTime now);
    List<MovieShow> findByTheatreIdAndScreenAndStartsAtBetween(Long theatreId,String screen,LocalDateTime from,LocalDateTime to);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from MovieShow s where s.id = :id")
    Optional<MovieShow> lockById(@Param("id") Long id);
}
