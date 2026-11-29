package com.stagefront.bookingservice.client;

import com.stagefront.bookingservice.dto.ApiResponse;
import com.stagefront.bookingservice.dto.EventReservationPayload;
import com.stagefront.bookingservice.exception.DownstreamServiceException;
import com.stagefront.bookingservice.exception.InsufficientCapacityException;
import com.stagefront.bookingservice.exception.ResourceNotFoundException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Component
public class EventServiceClient {

    private static final String EVENT_SERVICE_BASE_URL = "http://EVENT-SERVICE/api/events";

    private final RestClient restClient;

    public EventServiceClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.build();
    }

    public EventReservationPayload reserveSeats(Long eventId, int quantity, String bearerToken) {
        return postSeatAction(eventId, quantity, bearerToken, "reserve");
    }

    public EventReservationPayload releaseSeats(Long eventId, int quantity, String bearerToken) {
        return postSeatAction(eventId, quantity, bearerToken, "release");
    }

    private EventReservationPayload postSeatAction(
            Long eventId,
            int quantity,
            String bearerToken,
            String action) {
        try {
            RestClient.RequestBodySpec spec = restClient.post()
                    .uri(EVENT_SERVICE_BASE_URL + "/{id}/" + action, eventId)
                    .contentType(MediaType.APPLICATION_JSON);

            if (bearerToken != null && !bearerToken.isBlank()) {
                spec = spec.header(HttpHeaders.AUTHORIZATION, bearerToken);
            }

            ApiResponse<EventReservationPayload> response = spec
                    .body(Map.of("quantity", quantity))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (response == null || response.data() == null) {
                throw new DownstreamServiceException("Empty response from EVENT-SERVICE during " + action);
            }
            return response.data();
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResourceNotFoundException("Event not found with ID: " + eventId);
            }
            if (ex.getStatusCode() == HttpStatus.CONFLICT) {
                throw new InsufficientCapacityException("Insufficient seats available for event ID: " + eventId);
            }
            if (ex.getStatusCode() == HttpStatus.BAD_REQUEST) {
                throw new IllegalStateException("Invalid seat " + action + " request for event ID: " + eventId);
            }
            throw new DownstreamServiceException("EVENT-SERVICE rejected request: " + ex.getStatusCode());
        } catch (RestClientException ex) {
            throw new DownstreamServiceException("EVENT-SERVICE is currently unavailable: " + ex.getMessage());
        }
    }
}
