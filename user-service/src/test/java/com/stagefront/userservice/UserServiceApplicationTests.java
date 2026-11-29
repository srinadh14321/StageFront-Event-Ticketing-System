package com.stagefront.userservice;

import com.stagefront.userservice.entity.UserProfile;
import com.stagefront.userservice.repository.UserProfileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class UserServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserProfileRepository repository;

    @Test
    void contextLoads() {
        // Verifies the application context starts successfully
    }

    @Test
    void swaggerUiIsAccessible() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void apiDocsIsAccessible() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void getMyProfileWithoutAuthReturns403() throws Exception {
        mockMvc.perform(get("/users/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getProfileByIdNotFoundReturns404() throws Exception {
        // Add a fake profile then look up a different ID
        UserProfile p = new UserProfile();
        p.setAuthUserId(999L);
        p.setEmail("test@test.com");
        p.setRole("USER");
        repository.save(p);

        mockMvc.perform(get("/users/9999")
                .header("X-User-Email", "test@test.com")
                .header("X-User-Role", "ADMIN"))
                .andExpect(status().isNotFound());
    }

    @Test
    void repositorySaveAndFind() {
        UserProfile p = new UserProfile();
        p.setAuthUserId(1L);
        p.setEmail("repo@test.com");
        p.setRole("USER");
        UserProfile saved = repository.save(p);
        assert saved.getId() != null;
        assert repository.findByEmail("repo@test.com").isPresent();
    }
}
