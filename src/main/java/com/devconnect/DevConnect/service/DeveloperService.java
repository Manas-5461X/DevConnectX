package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;

import java.util.List;
import java.util.Optional;

public interface DeveloperService {

    List<DeveloperResponse> getAllDevelopers();

    Optional<DeveloperResponse> getDeveloperById(Long id);

    List<DeveloperResponse> getDeveloperBySkill(String skill);

    DeveloperResponse createDeveloper(CreateDeveloperRequest createDeveloperRequest);

    DeveloperResponse replaceDeveloper(Long id, ReplaceDeveloperRequest replaceDeveloperRequest);

    DeveloperResponse updateDeveloper(Long id, UpdateDeveloperRequest updateDeveloperRequest);
}
