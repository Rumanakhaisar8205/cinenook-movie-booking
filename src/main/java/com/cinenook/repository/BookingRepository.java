package com.cinenook.repository;
import com.cinenook.domain.Booking;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface BookingRepository extends JpaRepository<Booking,Long>{
    List<Booking> findByAccountIdOrderByBookedAtDesc(Long accountId);
    Optional<Booking> findByReferenceAndAccountId(String reference,Long accountId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.reference=:ref and b.account.id=:accountId")
    Optional<Booking> lockOwned(@Param("ref") String reference,@Param("accountId") Long accountId);
}
