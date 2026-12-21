package com.cinenook.repository;
import com.cinenook.domain.Theatre;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface TheatreRepository extends JpaRepository<Theatre,Long>{
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Theatre t where t.id=:id")
    Optional<Theatre> lockById(@Param("id") Long id);
}
