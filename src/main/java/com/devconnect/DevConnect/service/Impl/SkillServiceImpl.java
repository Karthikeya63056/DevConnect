package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.exception.RequestValidationException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepository;

    public SkillServiceImpl(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    public List<SkillResponseDTO> getAllSkills() {
        return skillRepository.findAll()
                .stream()
                .map(SkillResponseDTO::from)
                .sorted(Comparator.comparing(SkillResponseDTO::getName,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    @Override
    public SkillResponseDTO getSkillById(Long skillId) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill", "id", skillId));
        return SkillResponseDTO.from(skill);
    }

    @Override
    public List<Skill> resolveSkills(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }

        // Reject malformed lists instead of silently dropping entries:
        // null entries and non-positive IDs are a client mistake (400), and
        // duplicate IDs are rejected rather than collapsed (400).
        for (Long id : skillIds) {
            if (id == null || id <= 0) {
                throw new RequestValidationException(
                        "skillIds must be an array of positive skill IDs; use [] to clear");
            }
        }
        Set<Long> uniqueIds = new HashSet<>(skillIds);
        if (uniqueIds.size() != skillIds.size()) {
            throw new RequestValidationException("skillIds must not contain duplicates");
        }
        List<Long> requestedIds = new ArrayList<>(skillIds);

        List<Skill> found = skillRepository.findAllById(requestedIds);

        if (found.size() != requestedIds.size()) {
            Set<Long> foundIds = new HashSet<>();
            for (Skill skill : found) {
                foundIds.add(skill.getId());
            }
            Long missingId = requestedIds.stream()
                    .filter(id -> !foundIds.contains(id))
                    .findFirst()
                    .orElse(null);
            throw new ResourceNotFoundException("Skill", "id", missingId);
        }

        // Mutable list: entities replace their collection contents with it.
        return new ArrayList<>(found);
    }
}
