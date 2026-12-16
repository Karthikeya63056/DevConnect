package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.RequestValidationException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Transaction boundaries matter here: response DTOs are built from lazy JPA
 * collections (skills, projectsOwned), so every method runs inside a
 * transaction (open-in-view is disabled in application.properties).
 */
@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillService skillService;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillService skillService) {
        this.developerRepository = developerRepository;
        this.skillService = skillService;
    }

    @Override
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    @Override
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        return DeveloperResponseDTO.from(findDeveloperOrThrow(developerId));
    }

    @Override
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new RequestValidationException("skill must not be blank");
        }
        return developerRepository.getDeveloperBySkill(skill.trim())
                .stream()
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO dto) {
        if (developerRepository.existsByEmailIgnoreCaseOrPhoneNumber(dto.getEmail(), dto.getPhoneNumber())) {
            throw new DuplicateResourceException("Developer",
                    "email '" + dto.getEmail() + "' or phone number '" + dto.getPhoneNumber() + "'");
        }

        Developer developer = new Developer();
        applyEditableFields(developer, dto.getName(), dto.getEmail(), dto.getPhoneNumber(),
                dto.getBio(), dto.getGithubUrl(), dto.getLinkedInUrl(), dto.getYearsOfExperience());
        developer.setSkills(skillService.resolveSkills(dto.getSkillIds()));

        // IDENTITY id generation inserts immediately, so @PrePersist
        // (createdAt / updatedAt) has already run when we map the response.
        Developer saved = developerRepository.save(developer);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO dto) {
        Developer developer = findDeveloperOrThrow(developerId);
        ensureEmailAndPhoneAvailable(developerId, dto.getEmail(), dto.getPhoneNumber());

        applyEditableFields(developer, dto.getName(), dto.getEmail(), dto.getPhoneNumber(),
                dto.getBio(), dto.getGithubUrl(), dto.getLinkedInUrl(), dto.getYearsOfExperience());
        // PUT is a full replacement: omitted skillIds means "no skills".
        developer.setSkills(skillService.resolveSkills(dto.getSkillIds()));

        // saveAndFlush so @PreUpdate refreshes updatedAt before we map the response.
        Developer saved = developerRepository.saveAndFlush(developer);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO dto) {
        Developer developer = findDeveloperOrThrow(developerId);

        // Only check uniqueness if one of the unique fields is actually being changed.
        if (dto.getEmail() != null || dto.getPhoneNumber() != null) {
            String effectiveEmail = dto.getEmail() != null ? dto.getEmail() : developer.getEmail();
            String effectivePhone = dto.getPhoneNumber() != null ? dto.getPhoneNumber() : developer.getPhoneNumber();
            ensureEmailAndPhoneAvailable(developerId, effectiveEmail, effectivePhone);
        }

        // Null means "not supplied" (or explicit JSON null, which is documented
        // as identical to omitted): the field is left untouched.
        if (dto.getName() != null) developer.setName(dto.getName());
        if (dto.getEmail() != null) developer.setEmail(dto.getEmail());
        if (dto.getPhoneNumber() != null) developer.setPhoneNumber(dto.getPhoneNumber());
        if (dto.getBio() != null) developer.setBio(dto.getBio());
        if (dto.getGithubUrl() != null) developer.setGitHubURL(dto.getGithubUrl());
        if (dto.getLinkedInUrl() != null) developer.setLinkedInURL(dto.getLinkedInUrl());
        if (dto.getYearsOfExperience() != null) developer.setYearsOfExperience(dto.getYearsOfExperience());
        if (dto.getSkillIds() != null) {
            // Empty array clears the skill set; null leaves it unchanged.
            developer.setSkills(skillService.resolveSkills(dto.getSkillIds()));
        }

        Developer saved = developerRepository.saveAndFlush(developer);
        return DeveloperResponseDTO.from(saved);
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));
    }

    private void ensureEmailAndPhoneAvailable(Long developerId, String email, String phoneNumber) {
        if (developerRepository.countOtherDevelopersWithEmailOrPhone(email, phoneNumber, developerId) > 0) {
            throw new DuplicateResourceException("Developer",
                    "email '" + email + "' or phone number '" + phoneNumber + "'");
        }
    }

    private void applyEditableFields(Developer developer,
                                     String name,
                                     String email,
                                     String phoneNumber,
                                     String bio,
                                     String githubUrl,
                                     String linkedInUrl,
                                     Double yearsOfExperience) {
        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phoneNumber);
        developer.setBio(bio);
        developer.setGitHubURL(githubUrl);
        developer.setLinkedInURL(linkedInUrl);
        developer.setYearsOfExperience(yearsOfExperience);
    }
}
