package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.RequestValidationException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Transaction boundaries matter here: response DTOs are built from lazy JPA
 * collections (skills, projectsOwned), so every method runs inside a
 * transaction (open-in-view is disabled in application.properties).
 *
 * PUT vs PATCH:
 *   PUT   - full replacement. Required fields must be present; nullable fields
 *           (githubUrl, linkedInUrl, yearsOfExperience) and skills are written
 *           as sent, so omitting them clears them.
 *   PATCH - presence-aware partial update. Fields absent from the JSON body are
 *           left unchanged; explicit JSON null clears optional nullable fields
 *           (githubUrl, linkedInUrl, yearsOfExperience) and is rejected with
 *           400 for required fields (name, email, phoneNumber, bio) and for
 *           skillIds (use [] to clear skills).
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
        return developerRepository.findAll(Sort.by(Sort.Direction.ASC, "developerId"))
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
        String name = requiredText(dto.getName(), "name");
        String email = normalizedEmail(dto.getEmail());
        String phoneNumber = requiredText(dto.getPhoneNumber(), "phoneNumber");
        String bio = requiredText(dto.getBio(), "bio");
        String githubUrl = optionalText(dto.getGithubUrl());
        String linkedInUrl = optionalText(dto.getLinkedInUrl());

        if (developerRepository.existsByEmailIgnoreCaseOrPhoneNumber(email, phoneNumber)) {
            throw new DuplicateResourceException("Developer",
                    "email '" + email + "' or phone number '" + phoneNumber + "'");
        }

        Developer developer = new Developer();
        applyEditableFields(developer, name, email, phoneNumber, bio,
                githubUrl, linkedInUrl, dto.getYearsOfExperience());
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

        String name = requiredText(dto.getName(), "name");
        String email = normalizedEmail(dto.getEmail());
        String phoneNumber = requiredText(dto.getPhoneNumber(), "phoneNumber");
        String bio = requiredText(dto.getBio(), "bio");
        String githubUrl = optionalText(dto.getGithubUrl());
        String linkedInUrl = optionalText(dto.getLinkedInUrl());

        ensureEmailAndPhoneAvailable(developerId, email, phoneNumber);

        // PUT is a full replacement: omitted nullable fields and omitted
        // skillIds are cleared.
        List<Skill> skills = skillService.resolveSkills(dto.getSkillIds());

        applyEditableFields(developer, name, email, phoneNumber, bio,
                githubUrl, linkedInUrl, dto.getYearsOfExperience());
        developer.setSkills(skills);

        // saveAndFlush so @PreUpdate refreshes updatedAt before we map the response.
        Developer saved = developerRepository.saveAndFlush(developer);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO dto) {
        Developer developer = findDeveloperOrThrow(developerId);

        // Resolve every supplied field BEFORE mutating the managed entity, so
        // a rejected field never leaves a half-applied object behind.
        String name = dto.hasField("name")
                ? requiredText(dto.getName(), "name") : developer.getName();
        String email = dto.hasField("email")
                ? normalizedEmail(dto.getEmail()) : developer.getEmail();
        String phoneNumber = dto.hasField("phoneNumber")
                ? requiredText(dto.getPhoneNumber(), "phoneNumber") : developer.getPhoneNumber();
        String bio = dto.hasField("bio")
                ? requiredText(dto.getBio(), "bio") : developer.getBio();
        // Explicit JSON null (or blank) clears these optional nullable columns.
        String githubUrl = dto.hasField("githubUrl")
                ? optionalText(dto.getGithubUrl()) : developer.getGitHubURL();
        String linkedInUrl = dto.hasField("linkedInUrl")
                ? optionalText(dto.getLinkedInUrl()) : developer.getLinkedInURL();
        // Explicit JSON null clears yearsOfExperience; omitted leaves it unchanged.
        Double yearsOfExperience = dto.hasField("yearsOfExperience")
                ? dto.getYearsOfExperience() : developer.getYearsOfExperience();

        // Only check uniqueness when a unique field is actually being changed.
        if (dto.hasField("email") || dto.hasField("phoneNumber")) {
            ensureEmailAndPhoneAvailable(developerId, email, phoneNumber);
        }

        List<Skill> skills = null;
        if (dto.hasField("skillIds")) {
            if (dto.getSkillIds() == null) {
                throw new RequestValidationException(
                        "skillIds must be an array; use [] to clear skills");
            }
            // Empty array clears the skill set.
            skills = skillService.resolveSkills(dto.getSkillIds());
        }

        applyEditableFields(developer, name, email, phoneNumber, bio,
                githubUrl, linkedInUrl, yearsOfExperience);
        if (skills != null) {
            developer.setSkills(skills);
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

    /** Required text (name, phoneNumber, bio): null/blank -> 400, stored trimmed. */
    private static String requiredText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new RequestValidationException(field + " must not be null or blank");
        }
        return value.trim();
    }

    /** Optional text (profile URLs): null or blank means "no value" (null), stored trimmed. */
    private static String optionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    /** Email is required, trimmed, and stored lowercase so duplicates are case-insensitive. */
    private static String normalizedEmail(String value) {
        return requiredText(value, "email").toLowerCase(Locale.ROOT);
    }
}
