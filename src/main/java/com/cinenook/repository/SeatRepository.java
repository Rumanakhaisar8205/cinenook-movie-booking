package com.cinenook.repository;
import com.cinenook.domain.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SeatRepository extends JpaRepository<Seat,Long>{
    List<Seat> findByShowIdOrderByIdAsc(Long showId);
    List<Seat> findByShowIdAndIdIn(Long showId,List<Long> ids);
    long countByShowIdAndStatus(Long showId,Seat.Status status);
}
