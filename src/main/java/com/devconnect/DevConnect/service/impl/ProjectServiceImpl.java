package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.DeveloperSummaryResponse;
import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequest;
import com.devconnect.DevConnect.dto.project.ProjectMemberResponse;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequest;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillRepository skillRepository
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProjectResponse> getProjectById(Long projectId) {
        return projectRepository.findById(projectId).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return projectRepository.getProjectsBySkill(skill.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Developer not found with id: " + developerId
            );
        }
        return projectRepository.getProjectsByDeveloperId(developerId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        String title = ServiceMappingSupport.requireNonBlank(request.getProjectTitle(), "projectTitle");
        String description = ServiceMappingSupport.requireNonBlank(
                request.getProjectDescription(), "projectDescription");
        if (request.getProjectOwnerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "projectOwnerId is required");
        }

        Developer owner = resolveDeveloper(request.getProjectOwnerId());
        String gitHubUrl = ServiceMappingSupport.trimToNull(request.getGitHubUrl());

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerId(title, owner.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has a project with title: " + title
            );
        }
        if (gitHubUrl != null && projectRepository.existsByGitHubUrlIgnoreCase(gitHubUrl)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A project with this gitHubUrl already exists"
            );
        }

        Project project = new Project();
        project.setProjectTitle(title);
        project.setProjectDescription(description);
        project.setProjectOwner(owner);
        project.setGitHubUrl(gitHubUrl);
        applyTechStack(project, request.getTechStack());
        applyMembers(project, request.getMembers());

        Project saved = projectRepository.saveAndFlush(project);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse replaceProject(Long projectId, ReplaceProjectRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        String title = ServiceMappingSupport.requireNonBlank(request.getProjectTitle(), "projectTitle");
        String description = ServiceMappingSupport.requireNonBlank(
                request.getProjectDescription(), "projectDescription");
        if (request.getProjectOwnerId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "projectOwnerId is required");
        }

        Developer owner = resolveDeveloper(request.getProjectOwnerId());
        String gitHubUrl = ServiceMappingSupport.trimToNull(request.getGitHubUrl());

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(
                title, owner.getId(), projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has another project with title: " + title
            );
        }
        if (gitHubUrl != null
                && projectRepository.existsByGitHubUrlIgnoreCaseAndProjectIdNot(gitHubUrl, projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another project with this gitHubUrl already exists"
            );
        }

        existing.setProjectTitle(title);
        existing.setProjectDescription(description);
        existing.setProjectOwner(owner);
        existing.setGitHubUrl(gitHubUrl);
        applyTechStack(existing, request.getTechStack());
        applyMembers(existing, request.getMembers());

        Project saved = projectRepository.saveAndFlush(existing);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, UpdateProjectRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));

        String targetTitle = existing.getProjectTitle();
        if (request.hasProjectTitle()) {
            targetTitle = ServiceMappingSupport.requireNonBlank(
                    request.getProjectTitle(), "projectTitle");
        }

        Developer targetOwner = existing.getProjectOwner();
        if (request.hasProjectOwnerId()) {
            if (request.getProjectOwnerId() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "projectOwnerId must not be null");
            }
            targetOwner = resolveDeveloper(request.getProjectOwnerId());
        }

        if ((request.hasProjectTitle() || request.hasProjectOwnerId())
                && projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(
                        targetTitle, targetOwner.getId(), projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Owner already has another project with title: " + targetTitle
            );
        }

        existing.setProjectTitle(targetTitle);
        existing.setProjectOwner(targetOwner);

        if (request.hasProjectDescription()) {
            existing.setProjectDescription(ServiceMappingSupport.requireNonBlank(
                    request.getProjectDescription(), "projectDescription"));
        }

        if (request.hasGitHubUrl()) {
            String gitHubUrl = ServiceMappingSupport.trimToNull(request.getGitHubUrl());
            if (gitHubUrl != null
                    && projectRepository.existsByGitHubUrlIgnoreCaseAndProjectIdNot(gitHubUrl, projectId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another project with this gitHubUrl already exists"
                );
            }
            existing.setGitHubUrl(gitHubUrl);
        }

        if (request.hasTechStack()) {
            applyTechStack(existing, request.getTechStack());
        }

        if (request.hasMembers()) {
            applyMembers(existing, request.getMembers());
        }

        Project saved = projectRepository.saveAndFlush(existing);
        return toResponse(saved);
    }

    private Developer resolveDeveloper(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Developer not found with id: " + developerId
                ));
    }

    private void applyTechStack(Project project, List<String> skillNames) {
        List<Skill> resolvedSkills = ServiceMappingSupport.resolveSkills(skillNames, skillRepository);
        project.setTechStack(resolvedSkills);
        project.setSkills(resolvedSkills.stream().map(Skill::getName).toList());
    }

    private void applyMembers(Project project, List<ProjectMemberRequest> memberRequests) {
        if (memberRequests == null || memberRequests.isEmpty()) {
            project.getMembers().clear();
            return;
        }

        Set<Long> requestedDeveloperIds = new HashSet<>();
        List<ProjectMemberRequest> validated = new ArrayList<>();
        for (ProjectMemberRequest memberRequest : memberRequests) {
            if (memberRequest == null || memberRequest.getDeveloperId() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Each member entry must include a valid developerId"
                );
            }
            if (!requestedDeveloperIds.add(memberRequest.getDeveloperId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Duplicate member developerId in request: " + memberRequest.getDeveloperId()
                );
            }
            validated.add(memberRequest);
        }

        Map<Long, ProjectMember> existingByDeveloperId = new HashMap<>();
        for (ProjectMember existingMember : project.getMembers()) {
            existingByDeveloperId.put(existingMember.getDeveloper().getId(), existingMember);
        }

        project.getMembers().removeIf(
                member -> !requestedDeveloperIds.contains(member.getDeveloper().getId()));

        for (ProjectMemberRequest memberRequest : validated) {
            ProjectMemberRole role = (memberRequest.getRole() != null)
                    ? memberRequest.getRole()
                    : ProjectMemberRole.MEMBER;
            ProjectMember existingMember = existingByDeveloperId.get(memberRequest.getDeveloperId());
            if (existingMember != null) {
                existingMember.setRole(role);
            } else {
                Developer developer = resolveDeveloper(memberRequest.getDeveloperId());
                ProjectMember newMember = new ProjectMember();
                newMember.setDeveloper(developer);
                newMember.setProject(project);
                newMember.setRole(role);
                project.getMembers().add(newMember);
            }
        }
    }

    private ProjectResponse toResponse(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(project.getProjectId());
        response.setProjectTitle(project.getProjectTitle());
        response.setProjectDescription(project.getProjectDescription());
        response.setGitHubUrl(project.getGitHubUrl());
        response.setProjectCreatedAt(project.getProjectCreatedAt());

        Developer owner = project.getProjectOwner();
        if (owner != null) {
            response.setProjectOwner(new DeveloperSummaryResponse(
                    owner.getId(),
                    owner.getName(),
                    owner.getEmail()
            ));
        }

        List<String> techStackNames = (project.getTechStack() == null)
                ? List.of()
                : project.getTechStack().stream().map(Skill::getName).toList();
        response.setTechStack(techStackNames);

        List<ProjectMemberResponse> memberResponses = (project.getMembers() == null)
                ? List.of()
                : project.getMembers().stream()
                .map(pm -> new ProjectMemberResponse(
                        pm.getDeveloper().getId(),
                        pm.getDeveloper().getName(),
                        pm.getRole(),
                        pm.getJoinedAt()
                ))
                .toList();
        response.setMembers(memberResponses);

        return response;
    }
}
