package it.pw22.museum.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import it.pw22.museum.entity.VisitSlot;

/** Reads scheduled visits and locks a visit for booking. */
public interface VisitRepository extends Repository<VisitSlot, Long> {

    /**
     * Get all future visits and the number of available places.
     *
     * @param nowUtc the current time in UTC
     * @return the visits in start time and identifier order
     */
    @Query("""
            select new it.pw22.museum.repository.VisitAvailability(
                visit.id, visit.title, visit.description, visit.startsAtUtc,
                visit.capacity - coalesce(sum(booking.participantCount), 0L))
            from VisitSlot visit
            left join Booking booking on booking.visitSlot = visit
            where visit.startsAtUtc > :nowUtc
            group by visit.id, visit.title, visit.description, visit.startsAtUtc, visit.capacity
            order by visit.startsAtUtc, visit.id
            """)
    List<VisitAvailability> findUpcoming(@Param("nowUtc") LocalDateTime nowUtc);

    /**
     * Lock the visit until the current transaction ends.
     *
     * @param id the visit identifier
     * @return the visit if it exists
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select visit from VisitSlot visit where visit.id = :id")
    Optional<VisitSlot> findForBooking(@Param("id") long id);
}
