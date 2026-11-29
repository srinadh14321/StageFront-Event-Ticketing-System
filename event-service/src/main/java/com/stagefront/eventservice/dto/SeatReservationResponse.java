package com.stagefront.eventservice.dto;

import java.math.BigDecimal;

public record SeatReservationResponse(
        Long eventId,
        String eventName,
        Integer quantity,
        Integer remainingSeats,
        BigDecimal ticketPrice,
        BigDecimal totalAmount
) {
}
