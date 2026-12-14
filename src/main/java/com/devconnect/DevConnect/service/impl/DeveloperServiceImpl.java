package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            SkillRepository skillRepository
    ) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeveloperResponse> getDeveloperById(Long id) {
        return developerRepository.findById(id).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getDeveloperBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return developerRepository.getDeveloperBySkill(skill.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        String name = validateName(request.getName());
        String phoneNumber = validatePhoneNumber(request.getPhoneNumber());
        String email = validateEmail(request.getEmail());
        String bio = validateBio(request.getBio());
        Double yearsOfExperience = validateYearsOfExperience(request.getYearsOfExperience());

        if (developerRepository.existsByEmailIgnoreCase(email)
                || developerRepository.existsByPhoneNumber(phoneNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Developer with the given email or phoneNumber already exists"
            );
        }

        Developer developer = new Developer();
        developer.setName(name);
        developer.setPhoneNumber(phoneNumber);
        developer.setEmail(email);
        developer.setBio(bio);
        developer.setCity(ServiceMappingSupport.trimToNull(request.getCity()));
        developer.setGithubInURL(ServiceMappingSupport.trimToNull(request.getGithubUrl()));
        developer.setLinkedInURL(ServiceMappingSupport.trimToNull(request.getLinkedInUrl()));
        developer.setYearsOfExperience(yearsOfExperience);
        developer.setSkills(ServiceMappingSupport.resolveSkills(request.getSkills(), skillRepository));

        Developer saved = developerRepository.saveAndFlush(developer);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse replaceDeveloper(Long id, ReplaceDeveloperRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + id));

        String name = validateName(request.getName());
        String phoneNumber = validatePhoneNumber(request.getPhoneNumber());
        String email = validateEmail(request.getEmail());
        String bio = validateBio(request.getBio());
        Double yearsOfExperience = validateYearsOfExperience(request.getYearsOfExperience());

        if (developerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)
                || developerRepository.existsByPhoneNumberAndIdNot(phoneNumber, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another developer with the given email or phoneNumber already exists"
            );
        }

        existing.setName(name);
        existing.setPhoneNumber(phoneNumber);
        existing.setEmail(email);
        existing.setBio(bio);
        existing.setCity(ServiceMappingSupport.trimToNull(request.getCity()));
        existing.setGithubInURL(ServiceMappingSupport.trimToNull(request.getGithubUrl()));
        existing.setLinkedInURL(ServiceMappingSupport.trimToNull(request.getLinkedInUrl()));
        existing.setYearsOfExperience(yearsOfExperience);
        existing.setSkills(ServiceMappingSupport.resolveSkills(request.getSkills(), skillRepository));
        existing.setUpdatedAt(LocalDateTime.now());

        Developer saved = developerRepository.saveAndFlush(existing);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long id, UpdateDeveloperRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }

        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + id));

        if (request.hasName()) {
            existing.setName(validateName(request.getName()));
        }
        if (request.hasPhoneNumber()) {
            String phoneNumber = validatePhoneNumber(request.getPhoneNumber());
            if (developerRepository.existsByPhoneNumberAndIdNot(phoneNumber, id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another developer with the given phoneNumber already exists"
                );
            }
            existing.setPhoneNumber(phoneNumber);
        }
        if (request.hasEmail()) {
            String email = validateEmail(request.getEmail());
            if (developerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another developer with the given email already exists"
                );
            }
            existing.setEmail(email);
        }
        if (request.hasBio()) {
            existing.setBio(validateBio(request.getBio()));
        }
        if (request.hasCity()) {
            existing.setCity(ServiceMappingSupport.trimToNull(request.getCity()));
        }
        if (request.hasGithubUrl()) {
            existing.setGithubInURL(ServiceMappingSupport.trimToNull(request.getGithubUrl()));
        }
        if (request.hasLinkedInUrl()) {
            existing.setLinkedInURL(ServiceMappingSupport.trimToNull(request.getLinkedInUrl()));
        }
        if (request.hasYearsOfExperience()) {
            existing.setYearsOfExperience(validateYearsOfExperience(request.getYearsOfExperience()));
        }
        if (request.hasSkills()) {
            existing.setSkills(ServiceMappingSupport.resolveSkills(request.getSkills(), skillRepository));
        }

        existing.setUpdatedAt(LocalDateTime.now());
        Developer saved = developerRepository.saveAndFlush(existing);
        return toResponse(saved);
    }

    private String validateName(String name) {
        return ServiceMappingSupport.requireMaxLength(
                ServiceMappingSupport.requireNonBlank(name, "name"), 100, "name");
    }

    private String validatePhoneNumber(String phoneNumber) {
        return ServiceMappingSupport.requireMaxLength(
                ServiceMappingSupport.requireNonBlank(phoneNumber, "phoneNumber"), 255, "phoneNumber");
    }

    private String validateEmail(String email) {
        return ServiceMappingSupport.requireMaxLength(
                ServiceMappingSupport.requireNonBlank(email, "email"), 255, "email");
    }

    private String validateBio(String bio) {
        return ServiceMappingSupport.requireMaxLength(
                ServiceMappingSupport.requireNonBlank(bio, "bio"), 1000, "bio");
    }

    private Double validateYearsOfExperience(Double years) {
        if (years != null && years < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "yearsOfExperience cannot be negative"
            );
        }
        return years;
    }

    private DeveloperResponse toResponse(Developer developer) {
        DeveloperResponse response = new DeveloperResponse();
        response.setId(developer.getId());
        response.setName(developer.getName());
        response.setPhoneNumber(developer.getPhoneNumber());
        response.setEmail(developer.getEmail());
        response.setBio(developer.getBio());
        response.setCity(developer.getCity());
        response.setYearsOfExperience(developer.getYearsOfExperience());
        response.setGithubUrl(developer.getGithubInURL());
        response.setLinkedInUrl(developer.getLinkedInURL());
        response.setCreatedAt(developer.getCreatedAt());
        response.setUpdatedAt(developer.getUpdatedAt());

        List<String> skillNames = (developer.getSkills() == null)
                ? List.of()
                : developer.getSkills().stream().map(Skill::getName).toList();
        response.setSkills(skillNames);

        List<Long> ownedProjectIds = (developer.getOwnedProjects() == null)
                ? List.of()
                : developer.getOwnedProjects().stream().map(Project::getProjectId).toList();
        response.setOwnedProjectIds(ownedProjectIds);

        List<Long> joinedProjectIds = (developer.getJoinedProjects() == null)
                ? List.of()
                : developer.getJoinedProjects().stream()
                .map(ProjectMember::getProject)
                .map(Project::getProjectId)
                .distinct()
                .toList();
        response.setJoinedProjectIds(joinedProjectIds);

        return response;
    }
}
