package it.pw22.museum.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Represents one reservation for a visit. */
@Entity
@Table(name = "booking")
public class Booking {

    @Id
    @Column(nullable = false, length = 36)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "visit_slot_id", nullable = false)
    private VisitSlot visitSlot;

    @Column(name = "participant_count", nullable = false)
    private int participantCount;

    @Column(name = "created_at_utc", nullable = false)
    private LocalDateTime createdAtUtc;

    @Column(length = 254)
    private String email;

    @Column(length = 32)
    private String phone;

    /** Create an instance for persistence. */
    protected Booking() {
    }

    /**
     * Create a booking with a new reference.
     *
     * @param reference the assigned reference
     * @param visitSlot the associated visit
     * @param participantCount the number of participants
     * @param createdAtUtc the booking time in UTC
     * @param email the guest email address
     * @param phone the guest telephone number
     */
    public Booking(String reference, VisitSlot visitSlot, int participantCount, LocalDateTime createdAtUtc,
                   String email, String phone) {
        this.reference = reference;
        this.visitSlot = visitSlot;
        this.participantCount = participantCount;
        this.createdAtUtc = createdAtUtc;
        this.email = email;
        this.phone = phone;
    }

    /**
     * Get the booking reference.
     *
     * @return the reference
     */
    public String getReference() {
        return reference;
    }

    /**
     * Get the associated visit.
     *
     * @return the visit
     */
    public VisitSlot getVisitSlot() {
        return visitSlot;
    }

    /**
     * Get the number of participants.
     *
     * @return the participant count
     */
    public int getParticipantCount() {
        return participantCount;
    }

    /**
     * Get the booking time in UTC.
     *
     * @return the booking time
     */
    public LocalDateTime getCreatedAtUtc() {
        return createdAtUtc;
    }
}
