package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Read-only skill catalogue.
 *
 * Not part of the two required modules — added so clients can discover the
 * skill IDs they need to send in `skillIds` when creating or updating
 * developers and projects. No write endpoints: the catalogue is seeded by
 * src/main/resources/data.sql.
 */
@RestController
@RequestMapping("/api/v1/skills")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @GetMapping
    public List<SkillResponseDTO> getAllSkills() {
        return skillService.getAllSkills();
    }

    @GetMapping("/{id}")
    public SkillResponseDTO getSkillById(@PathVariable Long id) {
        return skillService.getSkillById(id);
    }
}
