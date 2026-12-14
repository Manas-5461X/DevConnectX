package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeveloperServiceImplTest {

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    @InjectMocks
    private DeveloperServiceImpl developerService;

    @Test
    void createDeveloperResolvesSkillsAndMapsDto() {
        CreateDeveloperRequest request = new CreateDeveloperRequest(
                "Ada Lovelace",
                "9999999999",
                "ada@example.com",
                "Analytical engine pioneer",
                "London",
                List.of("Java", "java", "Spring Boot"),
                5.0,
                "https://github.com/ada",
                "https://linkedin.com/in/ada"
        );

        Skill javaSkill = new Skill("Java");
        javaSkill.setId(1L);
        Skill springSkill = new Skill("Spring Boot");
        springSkill.setId(2L);

        when(developerRepository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(false);
        when(developerRepository.existsByPhoneNumber("9999999999")).thenReturn(false);
        when(skillRepository.findByNameIgnoreCase("Java")).thenReturn(Optional.of(javaSkill));
        when(skillRepository.findByNameIgnoreCase("Spring Boot")).thenReturn(Optional.empty());
        when(skillRepository.save(any(Skill.class))).thenReturn(springSkill);
        when(developerRepository.saveAndFlush(any(Developer.class))).thenAnswer(inv -> {
            Developer d = inv.getArgument(0);
            d.setId(42L);
            return d;
        });

        DeveloperResponse response = developerService.createDeveloper(request);

        assertThat(response.getId()).isEqualTo(42L);
        assertThat(response.getSkills()).containsExactly("Java", "Spring Boot");
        assertThat(response.getCity()).isEqualTo("London");
        assertThat(response.getGithubUrl()).isEqualTo("https://github.com/ada");
    }

    @Test
    void createDeveloperDuplicateEmailThrows409() {
        CreateDeveloperRequest request = new CreateDeveloperRequest(
                "Ada", "9999999999", "ada@example.com", "Bio",
                null, null, null, null, null);
        when(developerRepository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(true);

        assertThatThrownBy(() -> developerService.createDeveloper(request))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void patchPreservesOmittedFieldsClearsNullableAndRejectsNullRequired() {
        Developer existing = new Developer("Ada", "ada@example.com", "9999999999");
        existing.setId(1L);
        existing.setBio("Original bio");
        existing.setCity("London");
        existing.setGithubInURL("https://github.com/ada");
        existing.setSkills(List.of(new Skill("Java")));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(developerRepository.saveAndFlush(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateDeveloperRequest patch = new UpdateDeveloperRequest();
        patch.setCity(null);
        patch.setBio("Updated bio");

        DeveloperResponse result = developerService.updateDeveloper(1L, patch);
        assertThat(result.getName()).isEqualTo("Ada");
        assertThat(result.getBio()).isEqualTo("Updated bio");
        assertThat(result.getCity()).isNull();
        assertThat(result.getGithubUrl()).isEqualTo("https://github.com/ada");
        assertThat(result.getSkills()).containsExactly("Java");

        UpdateDeveloperRequest invalidPatch = new UpdateDeveloperRequest();
        invalidPatch.setName(null);

        assertThatThrownBy(() -> developerService.updateDeveloper(1L, invalidPatch))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void replaceDeveloperReplacesAllEditableFieldsAndPreservesId() {
        Developer existing = new Developer("Old", "old@example.com", "111");
        existing.setId(5L);
        existing.setBio("Old bio");
        existing.setCity("Paris");
        existing.setSkills(List.of(new Skill("Python")));

        when(developerRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(developerRepository.existsByEmailIgnoreCaseAndIdNot("new@example.com", 5L)).thenReturn(false);
        when(developerRepository.existsByPhoneNumberAndIdNot("222", 5L)).thenReturn(false);
        when(developerRepository.saveAndFlush(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        ReplaceDeveloperRequest replace = new ReplaceDeveloperRequest();
        replace.setName("New");
        replace.setEmail("new@example.com");
        replace.setPhoneNumber("222");
        replace.setBio("New bio");

        DeveloperResponse result = developerService.replaceDeveloper(5L, replace);
        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getName()).isEqualTo("New");
        assertThat(result.getCity()).isNull();
        assertThat(result.getSkills()).isEmpty();
        assertThat(result.getUpdatedAt()).isNotNull();
    }
}
