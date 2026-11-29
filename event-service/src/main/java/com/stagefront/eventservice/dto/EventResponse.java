package com.stagefront.eventservice.dto;

import com.stagefront.eventservice.entity.Event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String eventName,
        String description,
        String venue,
        String category,
        LocalDateTime eventDate,
        BigDecimal ticketPrice,
        Integer totalSeats,
        Integer availableSeats,
        Boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getEventName(),
                event.getDescription(),
                event.getVenue(),
                event.getCategory(),
                event.getEventDate(),
                event.getTicketPrice(),
                event.getTotalSeats(),
                event.getAvailableSeats(),
                event.getActive(),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }
}
