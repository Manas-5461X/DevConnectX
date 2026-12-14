package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class ServiceMappingSupport {

    private ServiceMappingSupport() {}

    static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " is required and must not be blank"
            );
        }
        return value.trim();
    }

    static String requireMaxLength(String value, int maxLength, String fieldName) {
        if (value.length() > maxLength) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " must not exceed " + maxLength + " characters"
            );
        }
        return value;
    }

    static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    static List<Skill> resolveSkills(List<String> skillNames, SkillRepository skillRepository) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new ArrayList<>();
        }

        List<Skill> resolved = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (String rawName : skillNames) {
            if (rawName == null || rawName.isBlank()) {
                continue;
            }
            String trimmed = rawName.trim();
            String normalizedKey = trimmed.toLowerCase(Locale.ROOT);
            if (!seen.add(normalizedKey)) {
                continue;
            }
            Skill skill = skillRepository.findByNameIgnoreCase(trimmed)
                    .orElseGet(() -> skillRepository.save(new Skill(trimmed)));
            resolved.add(skill);
        }

        return resolved;
    }
}
