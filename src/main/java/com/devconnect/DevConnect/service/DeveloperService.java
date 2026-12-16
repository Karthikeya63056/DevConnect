package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;

import java.util.List;

/**
 * Developer use cases. All methods return DTOs — entities never cross the
 * controller boundary.
 */
public interface DeveloperService {

    List<DeveloperResponseDTO> getAllDevelopers();

    DeveloperResponseDTO getDeveloperById(Long developerId);

    List<DeveloperResponseDTO> getDevelopersBySkill(String skill);

    DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO createDeveloperRequestDTO);

    /** PUT: full replacement of the editable fields and skill set. */
    DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO updateDeveloperRequestDTO);

    /**
     * PATCH: presence-aware partial update. Omitted fields are unchanged;
     * explicit null clears optional nullable fields (githubUrl, linkedInUrl,
     * yearsOfExperience) and is rejected for required fields / skillIds.
     */
    DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO patchDeveloperRequestDTO);
}
