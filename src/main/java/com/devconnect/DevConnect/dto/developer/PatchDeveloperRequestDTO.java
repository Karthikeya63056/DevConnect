package com.devconnect.DevConnect.dto.developer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Request body for PATCH /api/v1/developers/{id} - partial update.
 *
 * SEMANTICS (also documented in README):
 *   - A field that is OMITTED in the JSON body is left unchanged.
 *   - A field sent as JSON null IS distinguished from an omitted field: every
 *     setter records its field name in suppliedFields.
 *       * Optional fields (githubUrl, linkedInUrl, yearsOfExperience) sent as
 *         null are CLEARED.
 *       * Required fields (name, email, phoneNumber, bio) sent as null or blank
 *         are rejected with 400.
 *       * skillIds sent as null is rejected with 400; send [] to clear skills.
 *   - skillIds, when present, replaces the whole skill set.
 *
 * There are no @NotBlank/@NotNull constraints here on purpose: omitted fields
 * are legal in a partial update. Format constraints (@Email, @Pattern, @Size,
 * @URL, @Min, @Max) only run when a non-null value is supplied.
 */
public class PatchDeveloperRequestDTO {

    private final Set<String> suppliedFields = new HashSet<>();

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
        suppliedFields.add("name");
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        suppliedFields.add("email");
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        suppliedFields.add("phoneNumber");
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
        suppliedFields.add("bio");
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
        suppliedFields.add("githubUrl");
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
        suppliedFields.add("linkedInUrl");
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
        suppliedFields.add("yearsOfExperience");
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds;
        suppliedFields.add("skillIds");
    }

    /** True when the JSON body contained this field, even with a null value. */
    public boolean hasField(String field) {
        return suppliedFields.contains(field);
    }
}
