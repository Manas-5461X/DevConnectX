package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.DeveloperSummaryResponse;
import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectMemberResponse;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequest;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.service.ProjectService;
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

@WebMvcTest(ProjectController.class)
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProjectService projectService;

    private ProjectResponse sampleProject() {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(10L);
        response.setProjectTitle("DevConnect API");
        response.setProjectDescription("Backend collaboration platform");
        response.setProjectOwner(new DeveloperSummaryResponse(1L, "Ada Lovelace", "ada@example.com"));
        response.setTechStack(List.of("Java", "PostgreSQL"));
        response.setGitHubUrl("https://github.com/org/devconnect");
        response.setMembers(List.of(new ProjectMemberResponse(
                2L, "Grace Hopper", ProjectMemberRole.MENTOR, LocalDateTime.of(2026, 12, 14, 10, 5))));
        response.setProjectCreatedAt(LocalDateTime.of(2026, 12, 14, 10, 0));
        return response;
    }

    @Test
    void createProjectReturns201WithBoundedDtos() throws Exception {
        when(projectService.createProject(any(CreateProjectRequest.class)))
                .thenReturn(sampleProject());

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect API",
                                  "projectDescription": "Backend collaboration platform",
                                  "projectOwnerId": 1,
                                  "techStack": ["Java", "PostgreSQL"],
                                  "gitHubUrl": "https://github.com/org/devconnect",
                                  "members": [
                                    { "developerId": 2, "role": "MENTOR" }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").value(10))
                .andExpect(jsonPath("$.projectOwner.id").value(1))
                .andExpect(jsonPath("$.projectOwner.name").value("Ada Lovelace"))
                .andExpect(jsonPath("$.members[0].developerId").value(2))
                .andExpect(jsonPath("$.members[0].role").value("MENTOR"));
    }

    @Test
    void getAllByIdSearchAndByDeveloper() throws Exception {
        when(projectService.getAllProjects()).thenReturn(List.of(sampleProject()));
        when(projectService.getProjectById(10L)).thenReturn(Optional.of(sampleProject()));
        when(projectService.getProjectById(999L)).thenReturn(Optional.empty());
        when(projectService.getProjectBySkill("Java")).thenReturn(List.of(sampleProject()));
        when(projectService.getProjectBySkill("Rust")).thenReturn(List.of());
        when(projectService.getProjectByDeveloperId(2L)).thenReturn(List.of(sampleProject()));
        when(projectService.getProjectByDeveloperId(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found"));

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectTitle").value("DevConnect API"));

        mockMvc.perform(get("/api/v1/projects/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(10));

        mockMvc.perform(get("/api/v1/projects/999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(10));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(get("/api/v1/projects/developer/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(10));

        mockMvc.perform(get("/api/v1/projects/developer/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void putAndPatchTrackProvidedAndExplicitNullFields() throws Exception {
        ProjectResponse updated = sampleProject();
        updated.setGitHubUrl(null);
        when(projectService.replaceProject(eq(10L), any(ReplaceProjectRequest.class)))
                .thenReturn(updated);
        when(projectService.updateProject(eq(10L), any(UpdateProjectRequest.class)))
                .thenReturn(updated);

        mockMvc.perform(put("/api/v1/projects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect API",
                                  "projectDescription": "Updated",
                                  "projectOwnerId": 1
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/projects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "gitHubUrl": null
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<UpdateProjectRequest> captor =
                ArgumentCaptor.forClass(UpdateProjectRequest.class);
        verify(projectService).updateProject(eq(10L), captor.capture());
        UpdateProjectRequest captured = captor.getValue();
        assertThat(captured.hasGitHubUrl()).isTrue();
        assertThat(captured.getGitHubUrl()).isNull();
        assertThat(captured.hasProjectTitle()).isFalse();
        assertThat(captured.hasTechStack()).isFalse();
        assertThat(captured.hasMembers()).isFalse();
    }
}
