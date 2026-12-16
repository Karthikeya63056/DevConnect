-- Run once as the PostgreSQL superuser (e.g. `psql -U postgres -f sql/create-database.sql`).
-- Replace <choose-a-password> with a password of your choice and set the SAME
-- value in the DB_PASSWORD environment variable before starting the app.
-- No password is committed to this repository.

CREATE ROLE devconnect_a WITH LOGIN PASSWORD '<choose-a-password>';
CREATE DATABASE devconnecta OWNER devconnect_a;
