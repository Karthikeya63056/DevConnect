package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.model.Skill;

import java.util.List;

public interface SkillService {

    /** Read-only catalogue of skills (used to discover valid skillIds). */
    List<SkillResponseDTO> getAllSkills();

    SkillResponseDTO getSkillById(Long skillId);

    /**
     * Resolves skill IDs to managed Skill entities before a relationship is
     * assigned. Duplicate IDs are collapsed. Unknown IDs raise
     * ResourceNotFoundException (HTTP 404). Null / empty input returns an
     * empty list, which is how a relationship is cleared.
     */
    List<Skill> resolveSkills(List<Long> skillIds);
}
