package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequest;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    @InjectMocks
    private ProjectServiceImpl projectService;

    private Developer dev(Long id, String name) {
        Developer d = new Developer(name, name.toLowerCase() + "@example.com", "900000000" + id);
        d.setId(id);
        d.setBio("Bio");
        return d;
    }

    @Test
    void createProjectResolvesOwnerMembersAndTechStack() {
        Developer owner = dev(1L, "Ada");
        Developer member = dev(2L, "Grace");
        Skill javaSkill = new Skill("Java");
        javaSkill.setId(10L);

        CreateProjectRequest request = new CreateProjectRequest();
        request.setProjectTitle("DevConnect");
        request.setProjectDescription("Collab platform");
        request.setProjectOwnerId(1L);
        request.setTechStack(List.of("Java"));
        request.setGitHubUrl("https://github.com/org/devconnect");
        request.setMembers(List.of(new ProjectMemberRequest(2L, ProjectMemberRole.ADMIN)));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(developerRepository.findById(2L)).thenReturn(Optional.of(member));
        when(projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerId("DevConnect", 1L))
                .thenReturn(false);
        when(projectRepository.existsByGitHubUrlIgnoreCase("https://github.com/org/devconnect"))
                .thenReturn(false);
        when(skillRepository.findByNameIgnoreCase("Java")).thenReturn(Optional.of(javaSkill));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(inv -> {
            Project p = inv.getArgument(0);
            p.setProjectId(100L);
            return p;
        });

        ProjectResponse response = projectService.createProject(request);

        assertThat(response.getProjectId()).isEqualTo(100L);
        assertThat(response.getProjectOwner().getId()).isEqualTo(1L);
        assertThat(response.getTechStack()).containsExactly("Java");
        assertThat(response.getMembers()).hasSize(1);
        assertThat(response.getMembers().get(0).getDeveloperId()).isEqualTo(2L);
        assertThat(response.getMembers().get(0).getRole()).isEqualTo(ProjectMemberRole.ADMIN);
    }

    @Test
    void createProjectMissingOwnerThrows404AndDuplicateMemberThrows409() {
        CreateProjectRequest missingOwner = new CreateProjectRequest();
        missingOwner.setProjectTitle("X");
        missingOwner.setProjectDescription("Desc");
        missingOwner.setProjectOwnerId(999L);

        when(developerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.createProject(missingOwner))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        Developer owner = dev(1L, "Ada");
        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerId("X", 1L))
                .thenReturn(false);

        CreateProjectRequest dupMember = new CreateProjectRequest();
        dupMember.setProjectTitle("X");
        dupMember.setProjectDescription("Desc");
        dupMember.setProjectOwnerId(1L);
        dupMember.setMembers(List.of(
                new ProjectMemberRequest(2L, ProjectMemberRole.MEMBER),
                new ProjectMemberRequest(2L, ProjectMemberRole.MENTOR)
        ));

        assertThatThrownBy(() -> projectService.createProject(dupMember))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void patchProjectPreservesUntouchedClearsNullableAndRejectsNullRequired() {
        Developer owner = dev(1L, "Ada");
        Project existing = new Project();
        existing.setProjectId(50L);
        existing.setProjectTitle("Original");
        existing.setProjectDescription("Orig desc");
        existing.setProjectOwner(owner);
        existing.setGitHubUrl("https://github.com/org/orig");
        existing.setTechStack(List.of(new Skill("Java")));
        existing.setMembers(new ArrayList<>());

        when(projectRepository.findById(50L)).thenReturn(Optional.of(existing));
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateProjectRequest patch = new UpdateProjectRequest();
        patch.setGitHubUrl(null);
        patch.setProjectDescription("New desc");

        ProjectResponse res = projectService.updateProject(50L, patch);
        assertThat(res.getProjectTitle()).isEqualTo("Original");
        assertThat(res.getProjectDescription()).isEqualTo("New desc");
        assertThat(res.getGitHubUrl()).isNull();
        assertThat(res.getTechStack()).containsExactly("Java");

        UpdateProjectRequest badPatch = new UpdateProjectRequest();
        badPatch.setProjectTitle(null);
        assertThatThrownBy(() -> projectService.updateProject(50L, badPatch))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void getProjectsByDeveloperIdChecksExistenceAndDelegatesToRepo() {
        when(developerRepository.existsById(999L)).thenReturn(false);
        assertThatThrownBy(() -> projectService.getProjectByDeveloperId(999L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        Developer owner = dev(1L, "Ada");
        Project project = new Project();
        project.setProjectId(10L);
        project.setProjectTitle("DevConnect");
        project.setProjectDescription("Desc");
        project.setProjectOwner(owner);
        ProjectMember pm = new ProjectMember();
        pm.setDeveloper(dev(2L, "Grace"));
        pm.setProject(project);
        pm.setRole(ProjectMemberRole.MEMBER);
        project.setMembers(new ArrayList<>(List.of(pm)));

        when(developerRepository.existsById(2L)).thenReturn(true);
        when(projectRepository.getProjectsByDeveloperId(2L)).thenReturn(List.of(project));

        List<ProjectResponse> results = projectService.getProjectByDeveloperId(2L);
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getProjectId()).isEqualTo(10L);
    }

    @Test
    void replaceProjectUpdatesMembersAndClearsOmittedOptionals() {
        Developer owner = dev(1L, "Ada");
        Developer oldMemberDev = dev(2L, "Grace");
        Developer newMemberDev = dev(3L, "Linus");

        Project existing = new Project();
        existing.setProjectId(10L);
        existing.setProjectTitle("Old");
        existing.setProjectDescription("Old desc");
        existing.setProjectOwner(owner);
        existing.setGitHubUrl("https://github.com/org/old");
        ProjectMember oldPm = new ProjectMember();
        oldPm.setDeveloper(oldMemberDev);
        oldPm.setProject(existing);
        oldPm.setRole(ProjectMemberRole.MEMBER);
        existing.setMembers(new ArrayList<>(List.of(oldPm)));

        when(projectRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(developerRepository.findById(3L)).thenReturn(Optional.of(newMemberDev));
        when(projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot("New", 1L, 10L))
                .thenReturn(false);
        when(projectRepository.saveAndFlush(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ReplaceProjectRequest replace = new ReplaceProjectRequest();
        replace.setProjectTitle("New");
        replace.setProjectDescription("New desc");
        replace.setProjectOwnerId(1L);
        replace.setMembers(List.of(new ProjectMemberRequest(3L, null)));

        ProjectResponse res = projectService.replaceProject(10L, replace);
        assertThat(res.getProjectTitle()).isEqualTo("New");
        assertThat(res.getGitHubUrl()).isNull();
        assertThat(res.getTechStack()).isEmpty();
        assertThat(res.getMembers()).hasSize(1);
        assertThat(res.getMembers().get(0).getDeveloperId()).isEqualTo(3L);
        assertThat(res.getMembers().get(0).getRole()).isEqualTo(ProjectMemberRole.MEMBER);
    }
}
