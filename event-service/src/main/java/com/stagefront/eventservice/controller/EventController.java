package com.stagefront.eventservice.controller;

import com.stagefront.eventservice.dto.ApiResponse;
import com.stagefront.eventservice.dto.EventRequest;
import com.stagefront.eventservice.dto.EventResponse;
import com.stagefront.eventservice.dto.SeatReservationRequest;
import com.stagefront.eventservice.dto.SeatReservationResponse;
import com.stagefront.eventservice.service.EventService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ResponseEntity<ApiResponse<EventResponse>> createEvent(
            @Valid @RequestBody EventRequest request) {
        EventResponse createdEvent = eventService.createEvent(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.created("Event created successfully", createdEvent));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<EventResponse>>> getAllEvents() {
        return ResponseEntity.ok(ApiResponse.ok("Active events retrieved", eventService.getAllEvents()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<EventResponse>> getEventById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Event retrieved", eventService.getEventById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ResponseEntity<ApiResponse<EventResponse>> updateEvent(
            @PathVariable Long id,
            @Valid @RequestBody EventRequest request) {
        EventResponse updatedEvent = eventService.updateEvent(id, request);
        return ResponseEntity.ok(ApiResponse.ok("Event updated successfully", updatedEvent));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ORGANIZER')")
    public ResponseEntity<Void> deleteEvent(@PathVariable Long id) {
        eventService.deleteEvent(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<EventResponse>>> searchEvents(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String keyword) {
        List<EventResponse> events;
        if (keyword != null && !keyword.isBlank()) {
            events = eventService.searchEventsByKeyword(keyword);
        } else if (name != null) {
            events = eventService.searchEventsByName(name);
        } else {
            events = eventService.getAllEvents();
        }
        return ResponseEntity.ok(ApiResponse.ok("Events search completed", events));
    }

    @GetMapping("/search/venue")
    public ResponseEntity<ApiResponse<List<EventResponse>>> searchEventsByVenue(@RequestParam String venue) {
        return ResponseEntity.ok(ApiResponse.ok("Events by venue retrieved", eventService.searchEventsByVenue(venue)));
    }

    @GetMapping("/upcoming")
    public ResponseEntity<ApiResponse<List<EventResponse>>> getUpcomingEvents() {
        return ResponseEntity.ok(ApiResponse.ok("Upcoming events retrieved", eventService.getUpcomingEvents()));
    }

    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<EventResponse>>> getAvailableEvents() {
        return ResponseEntity.ok(ApiResponse.ok("Available events retrieved", eventService.getAvailableEvents()));
    }

    @GetMapping("/page")
    public ResponseEntity<ApiResponse<Page<EventResponse>>> getEventsPaginated(
            @PageableDefault(page = 0, size = 10, sort = "eventDate") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Paginated events retrieved", eventService.getEventsPaginated(pageable)));
    }

    @PostMapping("/{id}/reserve")
    public ResponseEntity<ApiResponse<SeatReservationResponse>> reserveSeats(
            @PathVariable Long id,
            @Valid @RequestBody SeatReservationRequest request) {
        SeatReservationResponse response = eventService.reserveSeats(id, request.quantity());
        return ResponseEntity.ok(ApiResponse.ok("Seats reserved successfully", response));
    }

    @PostMapping("/{id}/release")
    public ResponseEntity<ApiResponse<SeatReservationResponse>> releaseSeats(
            @PathVariable Long id,
            @Valid @RequestBody SeatReservationRequest request) {
        SeatReservationResponse response = eventService.releaseSeats(id, request.quantity());
        return ResponseEntity.ok(ApiResponse.ok("Seats released successfully", response));
    }
}
