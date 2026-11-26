package it.pw22.museum.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import it.pw22.museum.entity.Booking;

/** Reads and inserts reservations. */
@Repository
public class BookingRepository {

    private final EntityManager entityManager;

    /**
     * Connect the repository to the current persistence context.
     *
     * @param entityManager the entity manager
     */
    public BookingRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * Read all bookings and their visits.
     *
     * @return the bookings in descending creation time and ascending reference order
     */
    public List<Booking> findAll() {
        return entityManager.createQuery("""
                select booking from Booking booking join fetch booking.visitSlot
                order by booking.createdAtUtc desc, booking.reference
                """, Booking.class)
                .getResultList();
    }

    /**
     * Count the places already booked for the locked visit.
     *
     * @param visitId the visit identifier
     * @return the number of places booked
     */
    public long countBookedPlaces(long visitId) {
        return entityManager.createQuery("""
                select coalesce(sum(booking.participantCount), 0L)
                from Booking booking
                where booking.visitSlot.id = :visitId
                """, Long.class)
                .setParameter("visitId", visitId)
                .getSingleResult();
    }

    /**
     * Insert a new booking in the current transaction.
     *
     * @param booking the new booking with its assigned reference
     */
    public void insert(Booking booking) {
        entityManager.persist(booking);
    }

    /**
     * Read the visit identifier for a booking reference.
     *
     * @param reference the booking reference
     * @return the visit identifier when the booking exists
     */
    public Optional<Long> findVisitIdByReference(String reference) {
        return entityManager.createQuery("""
                select booking.visitSlot.id from Booking booking where booking.reference = :reference
                """, Long.class)
                .setParameter("reference", reference)
                .getResultStream()
                .findFirst();
    }

    /**
     * Delete a booking only when its reference still belongs to the expected visit.
     *
     * @param reference the booking reference
     * @param visitId the locked visit identifier
     * @return the number of deleted bookings
     */
    public int deleteByReferenceAndVisitId(String reference, long visitId) {
        return entityManager.createQuery("""
                delete from Booking booking
                where booking.reference = :reference and booking.visitSlot.id = :visitId
                """)
                .setParameter("reference", reference)
                .setParameter("visitId", visitId)
                .executeUpdate();
    }
}
