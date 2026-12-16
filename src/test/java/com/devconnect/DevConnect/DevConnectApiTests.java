package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end HTTP integration tests for the Developer and Project modules.
 * Runs against an in-memory H2 database in PostgreSQL compatibility mode
 * (profile "test"), so no local PostgreSQL is required for "mvnw test".
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class DevConnectApiTests {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private DeveloperRepository developers;

    @Autowired
    private ProjectRepository projects;

    @Autowired
    private SkillRepository skills;

    @Autowired
    private JdbcTemplate jdbc;

    private final HttpClient client = HttpClient.newHttpClient();

    private Long javaSkillId;
    private Long sqlSkillId;
    private int phoneCounter;

    private record Result(int status, JsonNode body, String location) {
    }

    @BeforeEach
    void prepareDatabase() {
        projects.deleteAll();
        developers.deleteAll();
        skills.deleteAll();
        javaSkillId = skills.saveAndFlush(new Skill("Java", "LANGUAGE")).getId();
        sqlSkillId = skills.saveAndFlush(new Skill("SQL", "DATABASE")).getId();
        phoneCounter = 1000;
    }

    // ------------------------------------------------------------------ helpers

    private Result call(String method, String path, Object body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + path));
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            String payload = body instanceof String raw ? raw : mapper.writeValueAsString(body);
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(payload));
        }
        HttpResponse<String> response = client.send(request.build(),
                HttpResponse.BodyHandlers.ofString());
        JsonNode node = response.body() == null || response.body().isBlank()
                ? null : mapper.readTree(response.body());
        return new Result(response.statusCode(), node,
                response.headers().firstValue("Location").orElse(""));
    }

    /** Small map builder that tolerates null values. */
    private static Map<String, Object> body(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int index = 0; index < pairs.length; index += 2) {
            map.put((String) pairs[index], pairs[index + 1]);
        }
        return map;
    }

    private String nextPhone() {
        return "+9198765" + (phoneCounter++);
    }

    private Map<String, Object> developerBody(String label, List<Long> skillIds) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", label);
        body.put("email", label.toLowerCase(Locale.ROOT) + "@example.com");
        body.put("phoneNumber", nextPhone());
        body.put("bio", "Learning Spring Boot");
        body.put("yearsOfExperience", 1.5);
        body.put("skillIds", skillIds);
        return body;
    }

    private JsonNode createDeveloper(String label, List<Long> skillIds) throws Exception {
        Result result = call("POST", "/api/v1/developers", developerBody(label, skillIds));
        assertThat(result.status()).as(String.valueOf(result.body())).isEqualTo(201);
        assertThat(result.location())
                .isEqualTo("/api/v1/developers/" + result.body().get("id").asLong());
        return result.body();
    }

    private Map<String, Object> projectBody(String title, Long ownerId,
                                            List<Map<String, Object>> members) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectTitle", title);
        body.put("description", "A class project");
        body.put("ownerId", ownerId);
        if (members != null) {
            body.put("members", members);
        }
        return body;
    }

    private JsonNode createProject(String title, Long ownerId,
                                   List<Map<String, Object>> members) throws Exception {
        Result result = call("POST", "/api/v1/projects", projectBody(title, ownerId, members));
        assertThat(result.status()).as(String.valueOf(result.body())).isEqualTo(201);
        assertThat(result.location())
                .isEqualTo("/api/v1/projects/" + result.body().get("projectId").asLong());
        return result.body();
    }

    private static Map<String, Object> member(Long developerId, String role) {
        return Map.of("developerId", developerId, "role", role);
    }

    private static Set<String> fieldNames(JsonNode node) {
        Set<String> names = new HashSet<>();
        node.propertyNames().forEach(names::add);
        return names;
    }

    private static JsonNode memberOf(JsonNode project, long developerId) {
        for (JsonNode member : project.get("members")) {
            if (member.get("developerId").asLong() == developerId) {
                return member;
            }
        }
        return null;
    }

    private Long membershipRowId(long projectId, long developerId) {
        return jdbc.queryForObject(
                "select id from project_members where project_id = ? and developer_id = ?",
                Long.class, projectId, developerId);
    }

    private int membershipCount(long projectId) {
        Integer count = jdbc.queryForObject(
                "select count(*) from project_members where project_id = ?",
                Integer.class, projectId);
        return count == null ? 0 : count;
    }

    // ------------------------------------------------------------------ tests

    @Test
    void emptyListsAndSearchesAreArraysAndUnknownIdsAre404() throws Exception {
        for (String path : List.of("/api/v1/developers", "/api/v1/projects",
                "/api/v1/developers/search?skill=Rust", "/api/v1/projects/search?skill=Rust")) {
            Result result = call("GET", path, null);
            assertThat(result.status()).isEqualTo(200);
            assertThat(result.body().isArray()).isTrue();
            assertThat(result.body().size()).isZero();
        }
        for (String path : List.of("/api/v1/developers/999999", "/api/v1/projects/999999",
                "/api/v1/projects/developers/999999", "/api/v1/skills/999999")) {
            Result result = call("GET", path, null);
            assertThat(result.status()).as(path).isEqualTo(404);
            assertThat(result.body().get("status").asInt()).isEqualTo(404);
        }
    }

    @Test
    void developerCreateListAndGetUseBoundedResponseDtos() throws Exception {
        Map<String, Object> request = developerBody("Alice", List.of(sqlSkillId, javaSkillId));
        request.put("email", "ALICE@Example.COM");
        request.put("githubUrl", "https://github.com/alice");
        Result created = call("POST", "/api/v1/developers", request);
        assertThat(created.status()).as(String.valueOf(created.body())).isEqualTo(201);
        long id = created.body().get("id").asLong();
        assertThat(created.location()).isEqualTo("/api/v1/developers/" + id);
        JsonNode developer = created.body();

        assertThat(developer.get("email").asText()).isEqualTo("alice@example.com");
        assertThat(fieldNames(developer)).containsExactlyInAnyOrder(
                "id", "name", "email", "phoneNumber", "bio", "yearsOfExperience",
                "githubUrl", "linkedinUrl", "skills", "activeProjectCount",
                "createdAt", "updatedAt");
        // Skills are bounded summaries sorted by name, never the inverse entity graph.
        assertThat(developer.get("skills").size()).isEqualTo(2);
        assertThat(developer.get("skills").get(0).get("name").asText()).isEqualTo("Java");
        assertThat(developer.get("skills").get(1).get("name").asText()).isEqualTo("SQL");
        assertThat(fieldNames(developer.get("skills").get(0)))
                .containsExactlyInAnyOrder("id", "name", "category");
        assertThat(developer.get("activeProjectCount").asInt()).isZero();
        assertThat(developer.get("createdAt").asText()).isNotBlank();
        assertThat(developer.get("updatedAt").asText()).isNotBlank();

        assertThat(call("GET", "/api/v1/developers/" + id, null).body()).isEqualTo(developer);
        Result list = call("GET", "/api/v1/developers", null);
        assertThat(list.status()).isEqualTo(200);
        assertThat(list.body().size()).isEqualTo(1);
        assertThat(list.body().get(0)).isEqualTo(developer);
        assertThat(developers.findById(id).orElseThrow().getEmail()).isEqualTo("alice@example.com");
    }

    @Test
    void developerWithoutOptionalFieldsDefaultsToEmptySkillsAndNulls() throws Exception {
        Result created = call("POST", "/api/v1/developers", body(
                "name", "Minimal",
                "email", "minimal@example.com",
                "phoneNumber", nextPhone(),
                "bio", "Only the required fields"));
        assertThat(created.status()).as(String.valueOf(created.body())).isEqualTo(201);
        JsonNode developer = created.body();
        assertThat(developer.get("yearsOfExperience").isNull()).isTrue();
        assertThat(developer.get("githubUrl").isNull()).isTrue();
        assertThat(developer.get("linkedinUrl").isNull()).isTrue();
        assertThat(developer.get("skills").size()).isZero();
        assertThat(developer.get("activeProjectCount").asInt()).isZero();
    }

    @Test
    void developerPutReplacesOptionalValuesAndPreservesIdentityAndCreationTime() throws Exception {
        Map<String, Object> request = developerBody("Alice", List.of(javaSkillId, sqlSkillId));
        request.put("githubUrl", "https://github.com/alice");
        request.put("linkedInUrl", "https://www.linkedin.com/in/alice");
        request.put("yearsOfExperience", 3.5);
        Result created = call("POST", "/api/v1/developers", request);
        assertThat(created.status()).as(String.valueOf(created.body())).isEqualTo(201);
        JsonNode original = created.body();
        long id = original.get("id").asLong();

        // Full replacement omits githubUrl, linkedInUrl and yearsOfExperience on purpose.
        Map<String, Object> replacement = body(
                "name", "Alice Updated",
                "email", "alice@example.com",
                "phoneNumber", original.get("phoneNumber").asText(),
                "bio", "Replacement bio",
                "skillIds", List.of(sqlSkillId));
        Result put = call("PUT", "/api/v1/developers/" + id, replacement);
        assertThat(put.status()).as(String.valueOf(put.body())).isEqualTo(200);
        JsonNode updated = put.body();

        assertThat(updated.get("id")).isEqualTo(original.get("id"));
        assertThat(updated.get("createdAt")).isEqualTo(original.get("createdAt"));
        assertThat(updated.get("name").asText()).isEqualTo("Alice Updated");
        assertThat(updated.get("bio").asText()).isEqualTo("Replacement bio");
        assertThat(updated.get("githubUrl").isNull()).isTrue();
        assertThat(updated.get("linkedinUrl").isNull()).isTrue();
        assertThat(updated.get("yearsOfExperience").isNull()).isTrue();
        assertThat(updated.get("skills").size()).isEqualTo(1);
        assertThat(updated.get("skills").get(0).get("name").asText()).isEqualTo("SQL");
        assertThat(call("GET", "/api/v1/developers/" + id, null).body()).isEqualTo(updated);
    }

    @Test
    void developerPatchPreservesOmittedFieldsAndClearsExplicitOptionalNulls() throws Exception {
        Map<String, Object> request = developerBody("Alice", List.of(javaSkillId));
        request.put("githubUrl", "https://github.com/alice");
        request.put("linkedInUrl", "https://www.linkedin.com/in/alice");
        request.put("yearsOfExperience", 2.5);
        Result created = call("POST", "/api/v1/developers", request);
        assertThat(created.status()).isEqualTo(201);
        JsonNode original = created.body();
        long id = original.get("id").asLong();
        String path = "/api/v1/developers/" + id;

        // Only bio is supplied; every other field stays untouched.
        Result patch = call("PATCH", path, body("bio", "Updated bio"));
        assertThat(patch.status()).as(String.valueOf(patch.body())).isEqualTo(200);
        assertThat(patch.body().get("bio").asText()).isEqualTo("Updated bio");
        for (String field : List.of("id", "name", "email", "phoneNumber", "yearsOfExperience",
                "githubUrl", "linkedinUrl", "skills", "activeProjectCount", "createdAt")) {
            assertThat(patch.body().get(field)).as(field).isEqualTo(original.get(field));
        }

        // A null for a required field rejects the whole request: the valid nulls
        // in the same body must not be applied either.
        Result rejected = call("PATCH", path,
                body("githubUrl", null, "linkedInUrl", null, "name", null));
        assertThat(rejected.status()).as(String.valueOf(rejected.body())).isEqualTo(400);
        assertThat(call("GET", path, null).body().get("githubUrl"))
                .isEqualTo(original.get("githubUrl"));

        // Explicit null clears optional nullable fields on PATCH.
        Result cleared = call("PATCH", path,
                body("githubUrl", null, "linkedInUrl", null, "yearsOfExperience", null));
        assertThat(cleared.status()).as(String.valueOf(cleared.body())).isEqualTo(200);
        assertThat(cleared.body().get("githubUrl").isNull()).isTrue();
        assertThat(cleared.body().get("linkedinUrl").isNull()).isTrue();
        assertThat(cleared.body().get("yearsOfExperience").isNull()).isTrue();
        assertThat(cleared.body().get("bio").asText()).isEqualTo("Updated bio");
        assertThat(cleared.body().get("skills").size()).isEqualTo(1);

        // skillIds: [] clears; explicit null is rejected.
        Result skillsCleared = call("PATCH", path, body("skillIds", List.of()));
        assertThat(skillsCleared.status()).isEqualTo(200);
        assertThat(skillsCleared.body().get("skills").size()).isZero();
        Result nullSkills = call("PATCH", path, body("skillIds", null));
        assertThat(nullSkills.status()).as(String.valueOf(nullSkills.body())).isEqualTo(400);

        // Empty PATCH changes nothing; supplied name is trimmed.
        Result empty = call("PATCH", path, body());
        assertThat(empty.status()).isEqualTo(200);
        Result renamed = call("PATCH", path, body("name", "  Alice Renamed  "));
        assertThat(renamed.status()).as(String.valueOf(renamed.body())).isEqualTo(200);
        assertThat(renamed.body().get("name").asText()).isEqualTo("Alice Renamed");
        assertThat(renamed.body().get("createdAt")).isEqualTo(original.get("createdAt"));
    }

    @Test
    void developerRequiredNullsInvalidRelationsAndServerFieldsAreRejectedAtomically()
            throws Exception {
        JsonNode original = createDeveloper("Alice", List.of(javaSkillId));
        long id = original.get("id").asLong();
        String path = "/api/v1/developers/" + id;

        for (String field : List.of("name", "email", "phoneNumber", "bio", "skillIds")) {
            assertThat(call("PATCH", path, body(field, null)).status()).as(field).isEqualTo(400);
        }
        for (String field : List.of("name", "email", "phoneNumber", "bio")) {
            assertThat(call("PATCH", path, body(field, "   ")).status()).as(field).isEqualTo(400);
        }
        assertThat(call("PATCH", path, body("yearsOfExperience", -1)).status()).isEqualTo(400);
        assertThat(call("PATCH", path, body("skillIds", List.of(999999))).status()).isEqualTo(404);
        assertThat(call("PATCH", path, body("skillIds", List.of(javaSkillId, javaSkillId)))
                .status()).isEqualTo(400);
        assertThat(call("PATCH", path, body("skillIds", List.of(0))).status()).isEqualTo(400);

        List<Long> withNull = new ArrayList<>();
        withNull.add(javaSkillId);
        withNull.add(null);
        assertThat(call("PATCH", path, body("skillIds", withNull)).status()).isEqualTo(400);

        // Unknown / server-managed properties are rejected instead of ignored.
        for (String field : List.of("id", "developerId", "createdAt", "updatedAt", "unknownField")) {
            assertThat(call("PATCH", path, body(field, 1)).status()).as(field).isEqualTo(400);
        }
        Map<String, Object> postWithId = developerBody("Bob", List.of());
        postWithId.put("id", 77);
        assertThat(call("POST", "/api/v1/developers", postWithId).status()).isEqualTo(400);

        // POST / PUT validation still applies.
        assertThat(call("PUT", path, body("name", "Only name")).status()).isEqualTo(400);
        Map<String, Object> badYears = developerBody("Alice", List.of());
        badYears.put("yearsOfExperience", 99);
        assertThat(call("PUT", path, badYears).status()).isEqualTo(400);
        assertThat(call("GET", path, null).body()).isEqualTo(original);
    }

    @Test
    void duplicateDeveloperEmailPhoneReturn409AndUpdatesRollBack() throws Exception {
        Map<String, Object> aliceRequest = developerBody("Alice", List.of());
        Result aliceCreated = call("POST", "/api/v1/developers", aliceRequest);
        assertThat(aliceCreated.status()).isEqualTo(201);
        JsonNode alice = aliceCreated.body();
        JsonNode bob = createDeveloper("Bob", List.of());
        long bobId = bob.get("id").asLong();
        String bobPath = "/api/v1/developers/" + bobId;

        Map<String, Object> caseDuplicate = developerBody("Charlie", List.of());
        caseDuplicate.put("email", "ALICE@EXAMPLE.COM");
        assertThat(call("POST", "/api/v1/developers", caseDuplicate).status()).isEqualTo(409);

        Map<String, Object> phoneDuplicate = developerBody("Charlie", List.of());
        phoneDuplicate.put("phoneNumber", alice.get("phoneNumber").asText());
        assertThat(call("POST", "/api/v1/developers", phoneDuplicate).status()).isEqualTo(409);

        // A rejected PATCH/PUT must roll back every field, not just the duplicate one.
        Result patchEmail = call("PATCH", bobPath,
                body("name", "Should roll back", "email", alice.get("email").asText()));
        assertThat(patchEmail.status()).as(String.valueOf(patchEmail.body())).isEqualTo(409);
        assertThat(call("GET", bobPath, null).body()).isEqualTo(bob);

        Result patchPhone = call("PATCH", bobPath,
                body("name", "Should roll back", "phoneNumber", alice.get("phoneNumber").asText()));
        assertThat(patchPhone.status()).isEqualTo(409);
        assertThat(call("GET", bobPath, null).body()).isEqualTo(bob);

        Result putConflict = call("PUT", bobPath, body(
                "name", "Should roll back",
                "email", alice.get("email").asText(),
                "phoneNumber", bob.get("phoneNumber").asText(),
                "bio", "Conflict"));
        assertThat(putConflict.status()).isEqualTo(409);
        assertThat(call("GET", bobPath, null).body()).isEqualTo(bob);

        // Updating Bob's own email is not a conflict with himself; it is normalised.
        Result selfEmail = call("PATCH", bobPath, body("email", "BOB@EXAMPLE.COM"));
        assertThat(selfEmail.status()).as(String.valueOf(selfEmail.body())).isEqualTo(200);
        assertThat(selfEmail.body().get("email").asText()).isEqualTo("bob@example.com");
        assertThat(selfEmail.body().get("name").asText()).isEqualTo("Bob");
    }

    @Test
    void developerSearchIsCaseInsensitiveAndMatchesActualSkills() throws Exception {
        JsonNode alice = createDeveloper("Alice", List.of(javaSkillId, sqlSkillId));
        createDeveloper("Bob", List.of(sqlSkillId));
        createDeveloper("Carol", List.of());

        Result javaSearch = call("GET", "/api/v1/developers/search?skill=jAvA", null);
        assertThat(javaSearch.status()).isEqualTo(200);
        assertThat(javaSearch.body().size()).isEqualTo(1);
        assertThat(javaSearch.body().get(0)).isEqualTo(alice);

        Result sqlSearch = call("GET", "/api/v1/developers/search?skill=%20SQL%20", null);
        assertThat(sqlSearch.status()).isEqualTo(200);
        assertThat(sqlSearch.body().size()).isEqualTo(2);
        assertThat(sqlSearch.body().get(0).get("name").asText()).isEqualTo("Alice");
        assertThat(sqlSearch.body().get(1).get("name").asText()).isEqualTo("Bob");

        Result noMatch = call("GET", "/api/v1/developers/search?skill=Rust", null);
        assertThat(noMatch.status()).isEqualTo(200);
        assertThat(noMatch.body().size()).isZero();
    }

    @Test
    void projectCreateListAndGetReturnOwnerAndMemberSummaries() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("id").asLong();
        long bob = createDeveloper("Bob", List.of()).get("id").asLong();
        long carol = createDeveloper("Carol", List.of()).get("id").asLong();

        Map<String, Object> request = projectBody("DevConnect", alice,
                List.of(member(bob, "CONTRIBUTOR"), member(carol, "ADMIN")));
        request.put("skillIds", List.of(javaSkillId, sqlSkillId));
        Result created = call("POST", "/api/v1/projects", request);
        assertThat(created.status()).as(String.valueOf(created.body())).isEqualTo(201);
        JsonNode project = created.body();
        long projectId = project.get("projectId").asLong();
        assertThat(created.location()).isEqualTo("/api/v1/projects/" + projectId);

        assertThat(fieldNames(project)).containsExactlyInAnyOrder(
                "projectId", "projectTitle", "description", "githubUrl", "owner",
                "techStack", "members", "memberCount", "createdAt");
        assertThat(project.get("owner").size()).isEqualTo(2);
        assertThat(project.get("owner").get("id").asLong()).isEqualTo(alice);
        assertThat(project.get("owner").get("name").asText()).isEqualTo("Alice");
        assertThat(project.get("techStack").size()).isEqualTo(2);
        assertThat(project.get("techStack").get(0).get("name").asText()).isEqualTo("Java");
        assertThat(project.get("techStack").get(1).get("name").asText()).isEqualTo("SQL");

        // Members are sorted by developerId and exposed as bounded summaries only.
        assertThat(project.get("members").size()).isEqualTo(2);
        assertThat(project.get("members").get(0).get("developerId").asLong()).isEqualTo(bob);
        assertThat(project.get("members").get(0).get("name").asText()).isEqualTo("Bob");
        assertThat(project.get("members").get(0).get("role").asText()).isEqualTo("CONTRIBUTOR");
        assertThat(project.get("members").get(0).get("joinedAt").asText()).isNotBlank();
        assertThat(fieldNames(project.get("members").get(0)))
                .containsExactlyInAnyOrder("developerId", "name", "role", "joinedAt");
        assertThat(project.get("members").get(1).get("developerId").asLong()).isEqualTo(carol);
        assertThat(project.get("members").get(1).get("role").asText()).isEqualTo("ADMIN");
        assertThat(project.get("memberCount").asInt()).isEqualTo(2);

        assertThat(call("GET", "/api/v1/projects/" + projectId, null).body()).isEqualTo(project);

        // role omitted -> defaults to CONTRIBUTOR.
        Map<String, Object> second = projectBody("Second project", alice,
                List.of(Map.of("developerId", bob)));
        Result secondCreated = call("POST", "/api/v1/projects", second);
        assertThat(secondCreated.status()).as(String.valueOf(secondCreated.body())).isEqualTo(201);
        assertThat(secondCreated.body().get("members").get(0).get("role").asText())
                .isEqualTo("CONTRIBUTOR");

        Result list = call("GET", "/api/v1/projects", null);
        assertThat(list.status()).isEqualTo(200);
        assertThat(list.body().size()).isEqualTo(2);
        assertThat(list.body().get(0).get("projectId").asLong()).isEqualTo(projectId);
    }

    @Test
    void projectPutReplacesFieldsOwnerMembersAndTechStack() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("id").asLong();
        long bob = createDeveloper("Bob", List.of()).get("id").asLong();
        long carol = createDeveloper("Carol", List.of()).get("id").asLong();

        Map<String, Object> request = projectBody("Before", alice,
                List.of(member(bob, "CONTRIBUTOR")));
        request.put("githubUrl", "https://github.com/example/before");
        request.put("skillIds", List.of(javaSkillId));
        Result created = call("POST", "/api/v1/projects", request);
        assertThat(created.status()).isEqualTo(201);
        JsonNode original = created.body();
        long projectId = original.get("projectId").asLong();
        String path = "/api/v1/projects/" + projectId;

        Map<String, Object> replacement = body(
                "projectTitle", "After",
                "description", "Replacement description",
                "ownerId", bob,
                "skillIds", List.of(sqlSkillId),
                "members", List.of(member(alice, "MENTOR")));
        Result put = call("PUT", path, replacement);
        assertThat(put.status()).as(String.valueOf(put.body())).isEqualTo(200);
        JsonNode updated = put.body();

        assertThat(updated.get("projectId")).isEqualTo(original.get("projectId"));
        assertThat(updated.get("createdAt")).isEqualTo(original.get("createdAt"));
        assertThat(updated.get("githubUrl").isNull()).isTrue();
        assertThat(updated.get("owner").get("id").asLong()).isEqualTo(bob);
        assertThat(updated.get("techStack").size()).isEqualTo(1);
        assertThat(updated.get("techStack").get(0).get("name").asText()).isEqualTo("SQL");
        assertThat(updated.get("members").size()).isEqualTo(1);
        assertThat(updated.get("members").get(0).get("developerId").asLong()).isEqualTo(alice);
        assertThat(updated.get("members").get(0).get("role").asText()).isEqualTo("MENTOR");
        assertThat(membershipCount(projectId)).isEqualTo(1);
        assertThat(call("GET", path, null).body()).isEqualTo(updated);

        // PUT omitting githubUrl, skillIds and members clears all of them.
        Result minimal = call("PUT", path, body(
                "projectTitle", "Minimal",
                "description", "No optional fields",
                "ownerId", carol));
        assertThat(minimal.status()).as(String.valueOf(minimal.body())).isEqualTo(200);
        assertThat(minimal.body().get("githubUrl").isNull()).isTrue();
        assertThat(minimal.body().get("techStack").size()).isZero();
        assertThat(minimal.body().get("members").size()).isZero();
        assertThat(minimal.body().get("memberCount").asInt()).isZero();
        assertThat(membershipCount(projectId)).isZero();
        assertThat(minimal.body().get("createdAt")).isEqualTo(original.get("createdAt"));

        // Explicit null for members on PUT is rejected and nothing changes.
        Result nullMembers = call("PUT", path, body(
                "projectTitle", "Should fail",
                "description", "members: null",
                "ownerId", carol,
                "members", null));
        assertThat(nullMembers.status()).as(String.valueOf(nullMembers.body())).isEqualTo(400);
        assertThat(call("GET", path, null).body()).isEqualTo(minimal.body());
    }

    @Test
    void projectPatchPreservesOmittedFieldsAndReconcilesMembers() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("id").asLong();
        long bob = createDeveloper("Bob", List.of()).get("id").asLong();
        long carol = createDeveloper("Carol", List.of()).get("id").asLong();

        Map<String, Object> request = projectBody("Original", alice,
                List.of(member(bob, "CONTRIBUTOR"), member(carol, "ADMIN")));
        request.put("githubUrl", "https://github.com/example/original");
        request.put("skillIds", List.of(javaSkillId));
        Result created = call("POST", "/api/v1/projects", request);
        assertThat(created.status()).isEqualTo(201);
        JsonNode original = created.body();
        long projectId = original.get("projectId").asLong();
        String path = "/api/v1/projects/" + projectId;
        Long bobRowId = membershipRowId(projectId, bob);
        String bobJoinedAt = memberOf(original, bob).get("joinedAt").asText();

        // Patch only the description; everything else stays as it was.
        Result patched = call("PATCH", path, body("description", "Patched description"));
        assertThat(patched.status()).as(String.valueOf(patched.body())).isEqualTo(200);
        assertThat(patched.body().get("description").asText()).isEqualTo("Patched description");
        for (String field : List.of("projectId", "projectTitle", "githubUrl", "owner",
                "techStack", "members", "memberCount", "createdAt")) {
            assertThat(patched.body().get(field)).as(field).isEqualTo(original.get(field));
        }

        // Changing roles keeps the membership row (same id and original joinedAt).
        Result roleChange = call("PATCH", path, body("members",
                List.of(member(bob, "ADMIN"), member(carol, "ADMIN"))));
        assertThat(roleChange.status()).as(String.valueOf(roleChange.body())).isEqualTo(200);
        assertThat(roleChange.body().get("members").size()).isEqualTo(2);
        assertThat(memberOf(roleChange.body(), bob).get("role").asText()).isEqualTo("ADMIN");
        assertThat(memberOf(roleChange.body(), bob).get("joinedAt").asText()).isEqualTo(bobJoinedAt);
        assertThat(membershipRowId(projectId, bob)).isEqualTo(bobRowId);
        assertThat(membershipCount(projectId)).isEqualTo(2);

        // Removing Carol deletes her row and keeps Bob's row untouched.
        Result removed = call("PATCH", path, body("members", List.of(member(bob, "MENTOR"))));
        assertThat(removed.status()).as(String.valueOf(removed.body())).isEqualTo(200);
        assertThat(removed.body().get("members").size()).isEqualTo(1);
        assertThat(memberOf(removed.body(), bob).get("role").asText()).isEqualTo("MENTOR");
        assertThat(memberOf(removed.body(), bob).get("joinedAt").asText()).isEqualTo(bobJoinedAt);
        assertThat(membershipRowId(projectId, bob)).isEqualTo(bobRowId);
        assertThat(membershipCount(projectId)).isEqualTo(1);

        // Empty array removes every membership.
        Result cleared = call("PATCH", path, body("members", List.of()));
        assertThat(cleared.status()).as(String.valueOf(cleared.body())).isEqualTo(200);
        assertThat(cleared.body().get("members").size()).isZero();
        assertThat(cleared.body().get("memberCount").asInt()).isZero();
        assertThat(membershipCount(projectId)).isZero();

        // Explicit null for a collection is rejected, not treated as "unchanged".
        Result nullMembers = call("PATCH", path, body("members", null));
        assertThat(nullMembers.status()).as(String.valueOf(nullMembers.body())).isEqualTo(400);

        // Explicit null clears githubUrl; other fields are untouched.
        Result githubCleared = call("PATCH", path, body("githubUrl", null));
        assertThat(githubCleared.status()).isEqualTo(200);
        assertThat(githubCleared.body().get("githubUrl").isNull()).isTrue();
        assertThat(githubCleared.body().get("projectTitle").asText()).isEqualTo("Original");
        assertThat(githubCleared.body().get("techStack").size()).isEqualTo(1);

        // Changing owner and trimming the title through PATCH.
        Result ownerChanged = call("PATCH", path, body("ownerId", carol));
        assertThat(ownerChanged.status()).isEqualTo(200);
        assertThat(ownerChanged.body().get("owner").get("id").asLong()).isEqualTo(carol);
        Result renamed = call("PATCH", path, body("projectTitle", "  Renamed  "));
        assertThat(renamed.status()).isEqualTo(200);
        assertThat(renamed.body().get("projectTitle").asText()).isEqualTo("Renamed");

        assertThat(call("PATCH", path, body("ownerId", null)).status()).isEqualTo(400);
        assertThat(call("PATCH", path, body("ownerId", 999999)).status()).isEqualTo(404);
        assertThat(call("GET", path, null).body().get("projectTitle").asText()).isEqualTo("Renamed");
        assertThat(call("GET", path, null).body().get("owner").get("id").asLong()).isEqualTo(carol);
    }

    @Test
    void projectsByDeveloperIncludesOwnershipAndMembershipOnce() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("id").asLong();
        long bob = createDeveloper("Bob", List.of()).get("id").asLong();
        long carol = createDeveloper("Carol", List.of()).get("id").asLong();
        long dave = createDeveloper("Dave", List.of()).get("id").asLong();

        long p1 = createProject("Owned and enrolled", alice,
                List.of(member(alice, "OWNER"), member(bob, "ADMIN"))).get("projectId").asLong();
        long p2 = createProject("Enrolled only", bob,
                List.of(member(alice, "MENTOR"))).get("projectId").asLong();
        long p3 = createProject("Owned only", carol, List.of()).get("projectId").asLong();

        Result aliceProjects = call("GET", "/api/v1/projects/developers/" + alice, null);
        assertThat(aliceProjects.status()).isEqualTo(200);
        assertThat(aliceProjects.body().size()).isEqualTo(2);
        assertThat(List.of(aliceProjects.body().get(0).get("projectId").asLong(),
                aliceProjects.body().get(1).get("projectId").asLong())).containsExactly(p1, p2);

        Result bobProjects = call("GET", "/api/v1/projects/developers/" + bob, null);
        assertThat(bobProjects.body().size()).isEqualTo(2);
        assertThat(List.of(bobProjects.body().get(0).get("projectId").asLong(),
                bobProjects.body().get(1).get("projectId").asLong())).containsExactly(p1, p2);

        Result carolProjects = call("GET", "/api/v1/projects/developers/" + carol, null);
        assertThat(carolProjects.body().size()).isEqualTo(1);
        assertThat(carolProjects.body().get(0).get("projectId").asLong()).isEqualTo(p3);

        // Known developer with no projects -> 200 []; unknown developer -> 404.
        Result daveProjects = call("GET", "/api/v1/projects/developers/" + dave, null);
        assertThat(daveProjects.status()).isEqualTo(200);
        assertThat(daveProjects.body().size()).isZero();
        assertThat(call("GET", "/api/v1/projects/developers/999999", null).status()).isEqualTo(404);

        // activeProjectCount counts owned projects (Carol owns p3 only).
        assertThat(call("GET", "/api/v1/developers/" + alice, null).body()
                .get("activeProjectCount").asInt()).isEqualTo(1);
        assertThat(call("GET", "/api/v1/developers/" + carol, null).body()
                .get("activeProjectCount").asInt()).isEqualTo(1);

        // Adding Alice as a member of p3 makes it appear for her too.
        Result added = call("PATCH", "/api/v1/projects/" + p3,
                body("members", List.of(member(alice, "MENTOR"))));
        assertThat(added.status()).isEqualTo(200);
        assertThat(call("GET", "/api/v1/projects/developers/" + alice, null).body().size())
                .isEqualTo(3);
    }

    @Test
    void projectSkillSearchMatchesTechStackCaseInsensitivelyWithoutDuplicates() throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("id").asLong();

        Map<String, Object> first = projectBody("Both skills", alice, List.of());
        first.put("skillIds", List.of(javaSkillId, sqlSkillId));
        long p1 = call("POST", "/api/v1/projects", first).body().get("projectId").asLong();

        Map<String, Object> second = projectBody("Java only", alice, List.of());
        second.put("skillIds", List.of(javaSkillId));
        long p2 = call("POST", "/api/v1/projects", second).body().get("projectId").asLong();

        createProject("No skills", alice, List.of());

        Result sql = call("GET", "/api/v1/projects/search?skill=SQL", null);
        assertThat(sql.status()).isEqualTo(200);
        assertThat(sql.body().size()).isEqualTo(1);
        assertThat(sql.body().get(0).get("projectId").asLong()).isEqualTo(p1);

        Result java = call("GET", "/api/v1/projects/search?skill=%20jAvA%20", null);
        assertThat(java.status()).isEqualTo(200);
        assertThat(java.body().size()).isEqualTo(2);
        assertThat(List.of(java.body().get(0).get("projectId").asLong(),
                java.body().get(1).get("projectId").asLong())).containsExactly(p1, p2);

        Result none = call("GET", "/api/v1/projects/search?skill=Rust", null);
        assertThat(none.status()).isEqualTo(200);
        assertThat(none.body().size()).isZero();
    }

    @Test
    void projectRequiredNullsUnknownIdsReadOnlyFieldsAndInvalidMembersRejectedAtomically()
            throws Exception {
        long alice = createDeveloper("Alice", List.of()).get("id").asLong();
        long bob = createDeveloper("Bob", List.of()).get("id").asLong();
        Map<String, Object> request = projectBody("Original", alice,
                List.of(member(bob, "CONTRIBUTOR")));
        request.put("skillIds", List.of(javaSkillId));
        Result created = call("POST", "/api/v1/projects", request);
        assertThat(created.status()).isEqualTo(201);
        JsonNode original = created.body();
        long projectId = original.get("projectId").asLong();
        String path = "/api/v1/projects/" + projectId;

        for (String field : List.of("projectTitle", "description", "ownerId", "skillIds", "members")) {
            assertThat(call("PATCH", path, body(field, null)).status()).as(field).isEqualTo(400);
        }
        for (String field : List.of("projectTitle", "description")) {
            assertThat(call("PATCH", path, body(field, "   ")).status()).as(field).isEqualTo(400);
        }

        assertThat(call("PATCH", path, body("ownerId", 999999)).status()).isEqualTo(404);
        assertThat(call("PATCH", path, body("skillIds", List.of(999999))).status()).isEqualTo(404);
        assertThat(call("PATCH", path, body("skillIds", List.of(javaSkillId, javaSkillId)))
                .status()).isEqualTo(400);
        assertThat(call("PATCH", path, body("members", List.of(member(999999L, "ADMIN"))))
                .status()).isEqualTo(404);

        // Malformed member entries.
        List<Map<String, Object>> duplicates = List.of(member(bob, "ADMIN"), member(bob, "MENTOR"));
        assertThat(call("PATCH", path, body("members", duplicates)).status()).isEqualTo(409);
        List<Map<String, Object>> withNullMember = new ArrayList<>();
        withNullMember.add(null);
        assertThat(call("PATCH", path, body("members", withNullMember)).status()).isEqualTo(400);
        assertThat(call("PATCH", path, body("members", List.of(Map.of("role", "ADMIN"))))
                .status()).isEqualTo(400);
        assertThat(call("PATCH", path, body("members", List.of(body("developerId", -1L, "role", "ADMIN"))))
                .status()).isEqualTo(400);
        assertThat(call("PATCH", path, body("members", List.of(body("developerId", bob, "role", null))))
                .status()).isEqualTo(400);
        assertThat(call("PATCH", path, body("members", List.of(body("developerId", bob, "role", "INVALID"))))
                .status()).isEqualTo(400);
        assertThat(call("PATCH", path, body("members",
                List.of(body("developerId", bob, "role", "ADMIN", "extra", 1)))).status())
                .isEqualTo(400);

        // Read-only / unknown project properties.
        for (String field : List.of("projectId", "createdAt", "unknownField")) {
            assertThat(call("PATCH", path, body(field, 1)).status()).as(field).isEqualTo(400);
        }

        // Create with explicit null members / unknown field, and PUT with null members.
        Map<String, Object> createNullMembers = projectBody("Bad", alice, null);
        createNullMembers.put("members", null);
        assertThat(call("POST", "/api/v1/projects", createNullMembers).status()).isEqualTo(400);

        Map<String, Object> createWithId = projectBody("Bad", alice, List.of());
        createWithId.put("projectId", 5);
        assertThat(call("POST", "/api/v1/projects", createWithId).status()).isEqualTo(400);

        Map<String, Object> putNullMembers = body(
                "projectTitle", "Bad", "description", "members null", "ownerId", alice);
        putNullMembers.put("members", null);
        assertThat(call("PUT", path, putNullMembers).status()).isEqualTo(400);

        assertThat(call("GET", path, null).body()).isEqualTo(original);
        assertThat(membershipCount(projectId)).isEqualTo(1);
    }

    @Test
    void unknownFieldsMalformedJsonAndBadParametersReturn400() throws Exception {
        JsonNode alice = createDeveloper("Alice", List.of());
        long aliceId = alice.get("id").asLong();

        // Malformed JSON and wrong value types.
        assertThat(call("POST", "/api/v1/developers", "{").status()).isEqualTo(400);
        Map<String, Object> badType = developerBody("Bob", List.of());
        badType.put("yearsOfExperience", "not-a-number");
        assertThat(call("POST", "/api/v1/developers", badType).status()).isEqualTo(400);

        // Unknown property on developer and project create.
        Map<String, Object> unknownDevField = developerBody("Bob", List.of());
        unknownDevField.put("nickname", "Bobby");
        assertThat(call("POST", "/api/v1/developers", unknownDevField).status()).isEqualTo(400);
        Map<String, Object> unknownProjectField = projectBody("Project", aliceId, List.of());
        unknownProjectField.put("deadline", "tomorrow");
        assertThat(call("POST", "/api/v1/projects", unknownProjectField).status()).isEqualTo(400);

        // Invalid enum value in members.
        Map<String, Object> invalidRole = projectBody("Project", aliceId, List.of());
        invalidRole.put("members", List.of(body("developerId", aliceId, "role", "INVALID")));
        assertThat(call("POST", "/api/v1/projects", invalidRole).status()).isEqualTo(400);

        // Bad path variables and query parameters.
        assertThat(call("GET", "/api/v1/developers/not-a-number", null).status()).isEqualTo(400);
        assertThat(call("GET", "/api/v1/projects/not-a-number", null).status()).isEqualTo(400);
        assertThat(call("GET", "/api/v1/developers/search", null).status()).isEqualTo(400);
        assertThat(call("GET", "/api/v1/developers/search?skill=%20", null).status()).isEqualTo(400);
        assertThat(call("GET", "/api/v1/projects/search?skill=%20", null).status()).isEqualTo(400);

        // Error bodies follow the ErrorResponseDTO shape.
        Result error = call("GET", "/api/v1/developers/999999", null);
        assertThat(error.body().get("status").asInt()).isEqualTo(404);
        assertThat(error.body().get("error").asText()).isEqualTo("Not Found");
        assertThat(error.body().get("message").asText()).contains("Developer");
        assertThat(error.body().get("path").asText()).isEqualTo("/api/v1/developers/999999");
        assertThat(error.body().get("timestamp").asText()).isNotBlank();
    }
}
