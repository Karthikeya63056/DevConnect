-- Idempotent skill catalogue seed.
-- Runs after Hibernate DDL (spring.jpa.defer-datasource-initialization=true)
-- on every startup. Each INSERT ... WHERE NOT EXISTS is a no-op once the skill
-- already exists, so restarting the app does not duplicate rows.
-- IDs are assigned by the identity sequence; discover them with
-- GET /api/v1/skills.

INSERT INTO skills (name, category)
SELECT 'Java', 'LANGUAGE'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE LOWER(name) = 'java');

INSERT INTO skills (name, category)
SELECT 'Python', 'LANGUAGE'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE LOWER(name) = 'python');

INSERT INTO skills (name, category)
SELECT 'TypeScript', 'LANGUAGE'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE LOWER(name) = 'typescript');

INSERT INTO skills (name, category)
SELECT 'PostgreSQL', 'DATABASE'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE LOWER(name) = 'postgresql');

INSERT INTO skills (name, category)
SELECT 'Spring Boot', 'FRAMEWORK'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE LOWER(name) = 'spring boot');

INSERT INTO skills (name, category)
SELECT 'React', 'FRAMEWORK'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE LOWER(name) = 'react');

INSERT INTO skills (name, category)
SELECT 'Node.js', 'RUNTIME'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE LOWER(name) = 'node.js');

INSERT INTO skills (name, category)
SELECT 'Docker', 'TOOL'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE LOWER(name) = 'docker');

INSERT INTO skills (name, category)
SELECT 'Kubernetes', 'TOOL'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE LOWER(name) = 'kubernetes');

INSERT INTO skills (name, category)
SELECT 'GraphQL', 'PROTOCOL'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE LOWER(name) = 'graphql');
