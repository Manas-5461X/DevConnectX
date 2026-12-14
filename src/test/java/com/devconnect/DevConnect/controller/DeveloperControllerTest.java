package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.service.DeveloperService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DeveloperController.class)
class DeveloperControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeveloperService developerService;

    private DeveloperResponse sampleDeveloper() {
        DeveloperResponse response = new DeveloperResponse();
        response.setId(1L);
        response.setName("Ada Lovelace");
        response.setPhoneNumber("9999999999");
        response.setEmail("ada@example.com");
        response.setBio("First programmer");
        response.setCity("London");
        response.setSkills(List.of("Java", "Spring Boot"));
        response.setYearsOfExperience(5.0);
        response.setGithubUrl("https://github.com/ada");
        response.setLinkedInUrl("https://linkedin.com/in/ada");
        response.setCreatedAt(LocalDateTime.of(2026, 12, 14, 10, 0));
        response.setUpdatedAt(LocalDateTime.of(2026, 12, 14, 10, 0));
        response.setOwnedProjectIds(List.of(10L));
        response.setJoinedProjectIds(List.of(10L, 11L));
        return response;
    }

    @Test
    void createDeveloperReturns201WithDto() throws Exception {
        when(developerService.createDeveloper(any(CreateDeveloperRequest.class)))
                .thenReturn(sampleDeveloper());

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ada Lovelace",
                                  "phoneNumber": "9999999999",
                                  "email": "ada@example.com",
                                  "bio": "First programmer",
                                  "city": "London",
                                  "skills": ["Java", "Spring Boot"],
                                  "yearsOfExperience": 5.0,
                                  "githubUrl": "https://github.com/ada",
                                  "linkedInUrl": "https://linkedin.com/in/ada"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Ada Lovelace"))
                .andExpect(jsonPath("$.skills[0]").value("Java"))
                .andExpect(jsonPath("$.ownedProjectIds[0]").value(10));
    }

    @Test
    void createDeveloperConflictReturns409() throws Exception {
        when(developerService.createDeveloper(any(CreateDeveloperRequest.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Duplicate"));

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ada Lovelace",
                                  "phoneNumber": "9999999999",
                                  "email": "ada@example.com",
                                  "bio": "First programmer"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void getAllAndByIdAndNotFound() throws Exception {
        when(developerService.getAllDevelopers()).thenReturn(List.of(sampleDeveloper()));
        when(developerService.getDeveloperById(1L)).thenReturn(Optional.of(sampleDeveloper()));
        when(developerService.getDeveloperById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("ada@example.com"));

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(get("/api/v1/developers/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchBySkillReturns200EvenWhenEmpty() throws Exception {
        when(developerService.getDeveloperBySkill("Java")).thenReturn(List.of(sampleDeveloper()));
        when(developerService.getDeveloperBySkill("Cobol")).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Cobol"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void putAndPatchTrackProvidedAndExplicitNullFields() throws Exception {
        DeveloperResponse updated = sampleDeveloper();
        updated.setCity(null);
        when(developerService.replaceDeveloper(eq(1L), any(ReplaceDeveloperRequest.class)))
                .thenReturn(updated);
        when(developerService.updateDeveloper(eq(1L), any(UpdateDeveloperRequest.class)))
                .thenReturn(updated);

        mockMvc.perform(put("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ada Lovelace",
                                  "phoneNumber": "9999999999",
                                  "email": "ada@example.com",
                                  "bio": "Updated bio"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/developers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "city": null
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<UpdateDeveloperRequest> captor =
                ArgumentCaptor.forClass(UpdateDeveloperRequest.class);
        verify(developerService).updateDeveloper(eq(1L), captor.capture());
        UpdateDeveloperRequest captured = captor.getValue();
        assertThat(captured.hasCity()).isTrue();
        assertThat(captured.getCity()).isNull();
        assertThat(captured.hasName()).isFalse();
        assertThat(captured.hasEmail()).isFalse();
        assertThat(captured.hasSkills()).isFalse();
    }
}
