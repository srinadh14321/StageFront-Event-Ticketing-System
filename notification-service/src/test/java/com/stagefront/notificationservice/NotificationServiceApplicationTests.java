package com.stagefront.notificationservice;

import com.stagefront.notificationservice.dto.NotificationRequest;
import com.stagefront.notificationservice.entity.NotificationType;
import com.stagefront.notificationservice.repository.NotificationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class NotificationServiceApplicationTests {

    @Autowired MockMvc mockMvc;
    @Autowired NotificationRepository repo;
    @Autowired ObjectMapper mapper;

    @Test
    void contextLoads() {}

    @Test
    void swaggerUiRedirects() throws Exception {
        mockMvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
    }

    @Test
    void apiDocsAccessible() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void sendNotificationViaApi() throws Exception {
        NotificationRequest req = new NotificationRequest();
        req.setUserEmail("test@demo.com");
        req.setTitle("Test Booking Confirmed");
        req.setMessage("Your booking #1 is confirmed!");
        req.setType(NotificationType.BOOKING_CONFIRMED);
        req.setReferenceId(1L);
        req.setReferenceType("BOOKING");

        mockMvc.perform(post("/notifications/send")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userEmail").value("test@demo.com"));
    }

    @Test
    void getNotificationsRequiresAuth() throws Exception {
        mockMvc.perform(get("/notifications/my")).andExpect(status().isForbidden());
    }

    @Test
    void getMyNotificationsWithHeaders() throws Exception {
        // Pre-seed data
        NotificationRequest req = new NotificationRequest();
        req.setUserEmail("user@test.com");
        req.setTitle("Event Reminder");
        req.setMessage("Your event starts tomorrow!");
        req.setType(NotificationType.EVENT_REMINDER);

        mockMvc.perform(post("/notifications/send")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/notifications/my")
                .header("X-User-Email", "user@test.com")
                .header("X-User-Role", "USER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void statsRequiresAdmin() throws Exception {
        mockMvc.perform(get("/notifications/stats")
                .header("X-User-Email", "user@test.com")
                .header("X-User-Role", "USER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void statsAccessibleByAdmin() throws Exception {
        mockMvc.perform(get("/notifications/stats")
                .header("X-User-Email", "admin@test.com")
                .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalNotifications").exists());
    }

    @Test
    void repositoryCountsWork() {
        long before = repo.count();
        assertThat(before).isGreaterThanOrEqualTo(0);
    }
}
