package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequest;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;

import java.util.List;
import java.util.Optional;

public interface ProjectService {

    List<ProjectResponse> getAllProjects();

    Optional<ProjectResponse> getProjectById(Long projectId);

    List<ProjectResponse> getProjectBySkill(String skill);

    List<ProjectResponse> getProjectByDeveloperId(Long developerId);

    ProjectResponse createProject(CreateProjectRequest createProjectRequest);

    ProjectResponse replaceProject(Long projectId, ReplaceProjectRequest replaceProjectRequest);

    ProjectResponse updateProject(Long projectId, UpdateProjectRequest updateProjectRequest);
}
