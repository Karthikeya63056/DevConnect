package com.devconnect.DevConnect.dto.skill;

import com.devconnect.DevConnect.model.Skill;

/**
 * Bounded summary of a Skill, embedded inside developer and project responses.
 * Deliberately does NOT expose the inverse JPA collections (developers /
 * projects) — those would create recursive entity graphs in the JSON.
 */
public class SkillResponseDTO {

    private Long id;
    private String name;
    private String category;

    public SkillResponseDTO() {}

    public static SkillResponseDTO from(Skill skill) {
        SkillResponseDTO dto = new SkillResponseDTO();
        dto.id = skill.getId();
        dto.name = skill.getName();
        dto.category = skill.getCategory();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }
}
