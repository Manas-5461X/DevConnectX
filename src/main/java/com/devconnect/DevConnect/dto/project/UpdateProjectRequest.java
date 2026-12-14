package com.devconnect.DevConnect.dto.project;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.List;

public class UpdateProjectRequest {

    private String projectTitle;
    private String projectDescription;
    private Long projectOwnerId;
    private List<String> techStack;
    private String gitHubUrl;
    private List<ProjectMemberRequest> members;

    @JsonIgnore
    private boolean projectTitleProvided;
    @JsonIgnore
    private boolean projectDescriptionProvided;
    @JsonIgnore
    private boolean projectOwnerIdProvided;
    @JsonIgnore
    private boolean techStackProvided;
    @JsonIgnore
    private boolean gitHubUrlProvided;
    @JsonIgnore
    private boolean membersProvided;

    public UpdateProjectRequest() {}

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
        this.projectTitleProvided = true;
    }

    public String getProjectDescription() {
        return projectDescription;
    }

    public void setProjectDescription(String projectDescription) {
        this.projectDescription = projectDescription;
        this.projectDescriptionProvided = true;
    }

    public Long getProjectOwnerId() {
        return projectOwnerId;
    }

    public void setProjectOwnerId(Long projectOwnerId) {
        this.projectOwnerId = projectOwnerId;
        this.projectOwnerIdProvided = true;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
        this.techStackProvided = true;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
        this.gitHubUrlProvided = true;
    }

    public List<ProjectMemberRequest> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequest> members) {
        this.members = members;
        this.membersProvided = true;
    }

    @JsonIgnore
    public boolean hasProjectTitle() {
        return projectTitleProvided;
    }

    @JsonIgnore
    public boolean hasProjectDescription() {
        return projectDescriptionProvided;
    }

    @JsonIgnore
    public boolean hasProjectOwnerId() {
        return projectOwnerIdProvided;
    }

    @JsonIgnore
    public boolean hasTechStack() {
        return techStackProvided;
    }

    @JsonIgnore
    public boolean hasGitHubUrl() {
        return gitHubUrlProvided;
    }

    @JsonIgnore
    public boolean hasMembers() {
        return membersProvided;
    }
}
