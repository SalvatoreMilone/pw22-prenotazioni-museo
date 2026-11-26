package it.pw22.museum.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Represents a visit at a scheduled time. */
@Entity
@Table(name = "visit_slot")
public class VisitSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 320)
    private String description;

    @Column(name = "starts_at_utc", nullable = false)
    private LocalDateTime startsAtUtc;

    @Column(nullable = false)
    private int capacity;

    /** Create an instance for persistence. */
    protected VisitSlot() {
    }

    /**
     * Get the database identifier.
     *
     * @return the identifier
     */
    public Long getId() {
        return id;
    }

    /**
     * Get the visit title.
     *
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Get the visit start time in UTC.
     *
     * @return the start time
     */
    public LocalDateTime getStartsAtUtc() {
        return startsAtUtc;
    }

    /**
     * Get the total number of places.
     *
     * @return the capacity
     */
    public int getCapacity() {
        return capacity;
    }
}
