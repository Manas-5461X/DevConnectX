package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.dto.developer.DeveloperSummaryResponse;

import java.time.LocalDateTime;
import java.util.List;

public class ProjectResponse {

    private Long projectId;
    private String projectTitle;
    private String projectDescription;
    private DeveloperSummaryResponse projectOwner;
    private List<String> techStack;
    private String gitHubUrl;
    private List<ProjectMemberResponse> members;
    private LocalDateTime projectCreatedAt;

    public ProjectResponse() {}

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getProjectDescription() {
        return projectDescription;
    }

    public void setProjectDescription(String projectDescription) {
        this.projectDescription = projectDescription;
    }

    public DeveloperSummaryResponse getProjectOwner() {
        return projectOwner;
    }

    public void setProjectOwner(DeveloperSummaryResponse projectOwner) {
        this.projectOwner = projectOwner;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
    }

    public List<ProjectMemberResponse> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberResponse> members) {
        this.members = members;
    }

    public LocalDateTime getProjectCreatedAt() {
        return projectCreatedAt;
    }

    public void setProjectCreatedAt(LocalDateTime projectCreatedAt) {
        this.projectCreatedAt = projectCreatedAt;
    }
}
