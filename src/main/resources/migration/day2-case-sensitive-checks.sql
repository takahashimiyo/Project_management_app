-- MySQL DDL commits implicitly. Verify existing values and back up before use.
ALTER TABLE users DROP CHECK chk_users_role,
 ADD CONSTRAINT chk_users_role CHECK (BINARY role IN ('ADMIN','USER'));
ALTER TABLE projects DROP CHECK chk_projects_status,
 ADD CONSTRAINT chk_projects_status CHECK (BINARY status IN ('NOT_STARTED','IN_PROGRESS','COMPLETED'));
ALTER TABLE tasks DROP CHECK chk_tasks_status, DROP CHECK chk_tasks_priority,
 ADD CONSTRAINT chk_tasks_status CHECK (BINARY status IN ('NOT_STARTED','IN_PROGRESS','COMPLETED')),
 ADD CONSTRAINT chk_tasks_priority CHECK (BINARY priority IN ('HIGH','MEDIUM','LOW'));
