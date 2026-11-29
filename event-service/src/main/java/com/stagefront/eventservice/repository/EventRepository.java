package com.stagefront.eventservice.repository;

import com.stagefront.eventservice.entity.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByEventNameContainingIgnoreCaseAndActiveTrue(String eventName);

    List<Event> findByVenueContainingIgnoreCaseAndActiveTrue(String venue);

    List<Event> findByCategoryIgnoreCaseAndActiveTrue(String category);

    List<Event> findByActiveTrue();

    Page<Event> findByActiveTrue(Pageable pageable);

    List<Event> findByEventDateAfterAndActiveTrue(LocalDateTime currentDate);

    List<Event> findByAvailableSeatsGreaterThanAndActiveTrue(Integer seats);

    Page<Event> findByEventNameContainingIgnoreCaseAndActiveTrue(String eventName, Pageable pageable);

    List<Event> findByTicketPriceBetweenAndActiveTrue(BigDecimal minPrice, BigDecimal maxPrice);

    Optional<Event> findByIdAndActiveTrue(Long id);

    @Query("""
            SELECT e FROM Event e
            WHERE e.active = true
            AND (
                LOWER(e.eventName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(e.venue) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(e.category) LIKE LOWER(CONCAT('%', :keyword, '%'))
            )
            """)
    List<Event> searchEvents(@Param("keyword") String keyword);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Event e
            SET e.availableSeats = e.availableSeats - :quantity,
                e.updatedAt = CURRENT_TIMESTAMP
            WHERE e.id = :eventId
            AND e.active = true
            AND e.availableSeats >= :quantity
            """)
    int reserveSeatsAtomically(@Param("eventId") Long eventId, @Param("quantity") int quantity);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Event e
            SET e.availableSeats = e.availableSeats + :quantity,
                e.updatedAt = CURRENT_TIMESTAMP
            WHERE e.id = :eventId
            AND e.active = true
            AND (e.availableSeats + :quantity) <= e.totalSeats
            """)
    int releaseSeatsAtomically(@Param("eventId") Long eventId, @Param("quantity") int quantity);
}
