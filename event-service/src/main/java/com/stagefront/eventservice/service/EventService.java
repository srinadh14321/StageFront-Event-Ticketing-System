package com.stagefront.eventservice.service;

import com.stagefront.eventservice.dto.EventRequest;
import com.stagefront.eventservice.dto.EventResponse;
import com.stagefront.eventservice.dto.SeatReservationResponse;
import com.stagefront.eventservice.entity.Event;
import com.stagefront.eventservice.exception.BadRequestException;
import com.stagefront.eventservice.exception.InsufficientCapacityException;
import com.stagefront.eventservice.exception.ResourceNotFoundException;
import com.stagefront.eventservice.repository.EventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class EventService {

    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public EventResponse createEvent(EventRequest request) {
        Event event = new Event();
        event.setEventName(request.getEventName());
        event.setDescription(request.getDescription());
        event.setVenue(request.getVenue());
        event.setCategory(request.getCategory());
        event.setEventDate(request.getEventDate());
        event.setTicketPrice(request.getTicketPrice());
        event.setTotalSeats(request.getTotalSeats());
        event.setAvailableSeats(request.getTotalSeats());
        event.setActive(true);

        Event saved = eventRepository.save(event);
        return EventResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getAllEvents() {
        return eventRepository.findByActiveTrue()
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EventResponse getEventById(Long id) {
        return EventResponse.from(findActiveEvent(id));
    }

    public EventResponse updateEvent(Long id, EventRequest request) {
        Event existingEvent = findActiveEvent(id);

        int bookedSeats = existingEvent.getTotalSeats() - existingEvent.getAvailableSeats();
        if (request.getTotalSeats() < bookedSeats) {
            throw new BadRequestException("Total capacity cannot be less than booked seats (" + bookedSeats + ")");
        }

        existingEvent.setEventName(request.getEventName());
        existingEvent.setDescription(request.getDescription());
        existingEvent.setVenue(request.getVenue());
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            existingEvent.setCategory(request.getCategory());
        }
        existingEvent.setEventDate(request.getEventDate());
        existingEvent.setTicketPrice(request.getTicketPrice());
        existingEvent.setTotalSeats(request.getTotalSeats());
        existingEvent.setAvailableSeats(request.getTotalSeats() - bookedSeats);

        return EventResponse.from(eventRepository.save(existingEvent));
    }

    public void deleteEvent(Long id) {
        Event event = findActiveEvent(id);
        event.setActive(false);
        eventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> searchEventsByName(String name) {
        return eventRepository.findByEventNameContainingIgnoreCaseAndActiveTrue(name)
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> searchEventsByVenue(String venue) {
        return eventRepository.findByVenueContainingIgnoreCaseAndActiveTrue(venue)
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> searchEventsByKeyword(String keyword) {
        return eventRepository.searchEvents(keyword)
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getUpcomingEvents() {
        return eventRepository.findByEventDateAfterAndActiveTrue(LocalDateTime.now())
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getAvailableEvents() {
        return eventRepository.findByAvailableSeatsGreaterThanAndActiveTrue(0)
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<EventResponse> getEventsPaginated(Pageable pageable) {
        return eventRepository.findByActiveTrue(pageable)
                .map(EventResponse::from);
    }

    public SeatReservationResponse reserveSeats(Long eventId, int quantity) {
        if (quantity <= 0) {
            throw new BadRequestException("Quantity must be greater than zero");
        }

        Event event = findActiveEvent(eventId);
        int updated = eventRepository.reserveSeatsAtomically(eventId, quantity);
        if (updated == 0) {
            throw new InsufficientCapacityException(
                    "Insufficient seats available for event '" + event.getEventName()
                            + "'. Available: " + event.getAvailableSeats() + ", Requested: " + quantity
            );
        }

        Event refreshed = findActiveEvent(eventId);
        BigDecimal totalAmount = refreshed.getTicketPrice().multiply(BigDecimal.valueOf(quantity));
        return new SeatReservationResponse(
                refreshed.getId(),
                refreshed.getEventName(),
                quantity,
                refreshed.getAvailableSeats(),
                refreshed.getTicketPrice(),
                totalAmount
        );
    }

    public SeatReservationResponse releaseSeats(Long eventId, int quantity) {
        if (quantity <= 0) {
            throw new BadRequestException("Quantity must be greater than zero");
        }

        Event event = findActiveEvent(eventId);
        int updated = eventRepository.releaseSeatsAtomically(eventId, quantity);
        if (updated == 0) {
            throw new BadRequestException(
                    "Cannot release " + quantity + " seats; would exceed total capacity of " + event.getTotalSeats()
            );
        }

        Event refreshed = findActiveEvent(eventId);
        BigDecimal totalAmount = refreshed.getTicketPrice().multiply(BigDecimal.valueOf(quantity));
        return new SeatReservationResponse(
                refreshed.getId(),
                refreshed.getEventName(),
                quantity,
                refreshed.getAvailableSeats(),
                refreshed.getTicketPrice(),
                totalAmount
        );
    }

    private Event findActiveEvent(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + id));
        if (!Boolean.TRUE.equals(event.getActive())) {
            throw new ResourceNotFoundException("Event with ID " + id + " is inactive");
        }
        return event;
    }
}
