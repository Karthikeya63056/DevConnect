package com.devconnect.DevConnect.dto.developer;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

import java.util.List;

/**
 * Request body for PATCH /api/v1/developers/{id} — partial update.
 *
 * SEMANTICS (also documented in README):
 *   - A field that is OMITTED in the JSON body is left unchanged.
 *   - A field sent as JSON null is treated the SAME as omitted (no change).
 *     This DTO uses plain nullable fields, so the service cannot tell "absent"
 *     from "explicit null"; both mean "do not touch".
 *   - Because of that, PATCH cannot clear a value. To clear nullable fields
 *     (githubUrl, linkedInUrl, yearsOfExperience, skills) use PUT, which is
 *     a full replacement.
 *   - skillIds, when present, replaces the whole skill set; an empty array
 *     [] clears it.
 *
 * There are no @NotBlank/@NotNull constraints here on purpose: missing fields
 * are legal in a partial update. Format constraints (@Email, @Pattern, @URL…)
 * only run when a value is supplied (null passes).
 */
public class PatchDeveloperRequestDTO {

    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @Email(message = "Email must be a valid email address.")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String email;

    @Size(min = 8, max = 16, message = "Phone number must be between 8 and 16 length")
    @Pattern(
            regexp = "^\\+[1-9]\\d{6,14}$",
            message = "Phone number must be in valid E.164 international format (e.g., +919876543210)"
    )
    private String phoneNumber;

    @Size(max = 2000, message = "Bio must not exceed 2000 characters")
    private String bio;

    @URL(message = "Please enter a valid URL")
    private String githubUrl;

    @URL(message = "Please enter a valid URL")
    private String linkedInUrl;

    @Min(value = 0, message = "Years of experience cannot be negative")
    @Max(value = 60, message = "Years of experience cannot exceed 60")
    private Double yearsOfExperience;

    private List<Long> skillIds;

    public PatchDeveloperRequestDTO() {}

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds;
    }
}
