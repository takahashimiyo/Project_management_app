CREATE TABLE IF NOT EXISTS users (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 username VARCHAR(50) NOT NULL, name VARCHAR(50) NOT NULL,
 email VARCHAR(254) DEFAULT NULL, password_hash VARCHAR(255) NOT NULL,
 role VARCHAR(20) NOT NULL DEFAULT 'USER',
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 created_by BIGINT DEFAULT NULL, updated_by BIGINT DEFAULT NULL,
 UNIQUE KEY uk_users_username (username),
 KEY idx_users_created_by (created_by), KEY idx_users_updated_by (updated_by),
 CONSTRAINT chk_users_role CHECK (BINARY role IN ('ADMIN','USER')),
 CONSTRAINT fk_users_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL ON UPDATE RESTRICT,
 CONSTRAINT fk_users_updated_by FOREIGN KEY (updated_by) REFERENCES users(id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS projects (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 name VARCHAR(100) NOT NULL, client_name VARCHAR(100) DEFAULT NULL,
 manager_id BIGINT NOT NULL, start_date DATE NOT NULL, due_date DATE NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED', description VARCHAR(1000) DEFAULT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 created_by BIGINT DEFAULT NULL, updated_by BIGINT DEFAULT NULL,
 KEY idx_projects_manager_due (manager_id,due_date), KEY idx_projects_due_date (due_date),
 KEY idx_projects_status_due (status,due_date), KEY idx_projects_created_by (created_by), KEY idx_projects_updated_by (updated_by),
 CONSTRAINT chk_projects_dates CHECK (start_date <= due_date),
 CONSTRAINT chk_projects_status CHECK (BINARY status IN ('NOT_STARTED','IN_PROGRESS','COMPLETED')),
 CONSTRAINT fk_projects_manager FOREIGN KEY (manager_id) REFERENCES users(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
 CONSTRAINT fk_projects_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL ON UPDATE RESTRICT,
 CONSTRAINT fk_projects_updated_by FOREIGN KEY (updated_by) REFERENCES users(id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS tasks (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 project_id BIGINT NOT NULL, name VARCHAR(100) NOT NULL, assignee_id BIGINT NOT NULL,
 start_date DATE NOT NULL, due_date DATE NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED',
 priority VARCHAR(10) DEFAULT 'MEDIUM', description VARCHAR(1000) DEFAULT NULL, completed_at DATETIME DEFAULT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 created_by BIGINT DEFAULT NULL, updated_by BIGINT DEFAULT NULL,
 KEY idx_tasks_project_start (project_id,start_date,due_date), KEY idx_tasks_assignee_due (assignee_id,due_date),
 KEY idx_tasks_status_due (status,due_date), KEY idx_tasks_due_date (due_date),
 KEY idx_tasks_created_by (created_by), KEY idx_tasks_updated_by (updated_by),
 CONSTRAINT chk_tasks_dates CHECK (start_date <= due_date),
 CONSTRAINT chk_tasks_status CHECK (BINARY status IN ('NOT_STARTED','IN_PROGRESS','COMPLETED')),
 CONSTRAINT chk_tasks_priority CHECK (BINARY priority IN ('HIGH','MEDIUM','LOW')),
 CONSTRAINT chk_tasks_completed_at CHECK ((status = 'COMPLETED' AND completed_at IS NOT NULL) OR (status IN ('NOT_STARTED','IN_PROGRESS') AND completed_at IS NULL)),
 CONSTRAINT fk_tasks_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
 CONSTRAINT fk_tasks_assignee FOREIGN KEY (assignee_id) REFERENCES users(id) ON DELETE RESTRICT ON UPDATE RESTRICT,
 CONSTRAINT fk_tasks_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL ON UPDATE RESTRICT,
 CONSTRAINT fk_tasks_updated_by FOREIGN KEY (updated_by) REFERENCES users(id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
