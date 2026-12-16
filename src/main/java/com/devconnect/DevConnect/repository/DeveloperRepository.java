package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    // ─── Methods Inherited from JpaRepository ────────────────────
    // These are automatically available — no implementation needed:
    //
    // Developer save(Developer developer)        → INSERT or UPDATE
    // Optional<Developer> findById(Long id)      → SELECT WHERE id = ?
    // List<Developer> findAll()                  → SELECT * FROM developers
    // Page<Developer> findAll(Pageable pageable) → paginated SELECT
    // void deleteById(Long id)                   → DELETE WHERE id = ?
    // boolean existsById(Long id)                → SELECT COUNT WHERE id = ?
    // long count()                               → SELECT COUNT(*)
    // void deleteAll()                           → DELETE all rows


    // ─── Derived Query Methods ────────────────────────────────────
    // Spring reads the method NAME and generates SQL automatically.
    // This is called "Query Method Derivation".

    /**
     * Derived query: SELECT * FROM developers WHERE email = ?
     * Spring parses: findBy → WHERE, Email → email column
     */
    Optional<Developer> findByEmail(String email);

    /**
     * SELECT COUNT(*) FROM developers WHERE LOWER(email) = LOWER(?) OR phone_number = ?
     * Used by create to reject a duplicate profile (HTTP 409). Email is
     * compared case-insensitively because addresses are stored lowercased.
     */
    boolean existsByEmailIgnoreCaseOrPhoneNumber(String email, String phoneNumber);

    /**
     * Duplicate check for PUT / PATCH: is any OTHER developer already using
     * this email or this phone number?
     *
     * Written as explicit JPQL instead of a derived name such as
     * existsByEmailOrPhoneNumberAndDeveloperIdNot because the derived form
     * groups as `email = ? OR (phone = ? AND id <> ?)` — AND binds tighter
     * than OR — which would let a duplicate email slip through. The brackets
     * below make the intent explicit.
     */
    @Query("""
            SELECT COUNT(d) FROM Developer d
            WHERE d.developerId <> :developerId
              AND (LOWER(d.email) = LOWER(:email) OR d.phoneNumber = :phoneNumber)
            """)
    long countOtherDevelopersWithEmailOrPhone(
            @Param("email") String email,
            @Param("phoneNumber") String phoneNumber,
            @Param("developerId") Long developerId);

    /**
     * Custom JPQL query for skill-based search.
     * JPQL (Java Persistence Query Language) uses entity class names and field
     * names, not table/column names.
     *
     * The starter compared the Skill entity itself to a string
     * (`LOWER(s) = LOWER(:skillName)`), which is not a valid path expression.
     * The comparison has to be on the skill's `name` property.
     *
     * DISTINCT is required because the M:N join produces one row per matching
     * skill, and a developer with the same skill twice would otherwise appear
     * twice in the response.
     */
    @Query("""
            SELECT DISTINCT d FROM Developer d
            JOIN d.skills s
            WHERE LOWER(s.name) = LOWER(:skillName)
            ORDER BY d.developerId
            """)
    List<Developer> getDeveloperBySkill(@Param("skillName") String skillName);

}
