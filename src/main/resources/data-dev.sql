START TRANSACTION;

INSERT INTO users (id, username, name, email, password_hash, role, created_by, updated_by)
VALUES
  (1, 'admin', '山田 太郎', 'admin@example.com', '{{ADMIN_HASH}}', 'ADMIN', NULL, NULL);

INSERT INTO users (id, username, name, email, password_hash, role, created_by, updated_by)
VALUES
  (2, 'staff01', '佐藤 花子', 'staff01@example.com', '{{STAFF01_HASH}}', 'USER', 1, 1),
  (3, 'staff02', '鈴木 健太', 'staff02@example.com', '{{STAFF02_HASH}}', 'USER', 1, 1);

INSERT INTO projects (id, name, client_name, manager_id, start_date, due_date, status, description, created_by, updated_by)
VALUES
  (1, '展示会ブース制作', '株式会社サンプル商事', 1, '2026-11-23', '2026-12-18', 'IN_PROGRESS', '展示会ブースのデザイン・制作・施工', 1, 1),
  (2, '新店舗サイン制作', '株式会社サンプルリテール', 1, '2026-12-01', '2026-12-25', 'NOT_STARTED', '新店舗の看板・案内サイン制作', 1, 1);

INSERT INTO tasks (id, project_id, name, assignee_id, start_date, due_date, status, priority, description, completed_at, created_by, updated_by)
VALUES
  (1, 1, 'デザイン案作成', 2, '2026-11-23', '2026-11-24', 'COMPLETED', 'HIGH', 'デザイン案を作成', '2026-11-24 17:00:00', 1, 2),
  (2, 1, 'クライアント確認', 1, '2026-11-25', '2026-11-26', 'COMPLETED', 'HIGH', '承認を取得', '2026-11-26 15:00:00', 1, 1),
  (3, 1, '入稿データ作成', 2, '2026-11-27', '2026-12-02', 'IN_PROGRESS', 'HIGH', '入稿データを作成', NULL, 1, 2),
  (4, 1, '制作・現地施工', 3, '2026-12-03', '2026-12-18', 'NOT_STARTED', 'MEDIUM', '出力・加工・設置施工', NULL, 1, 1),
  (5, 2, 'サインデザイン作成', 2, '2026-12-01', '2026-12-07', 'NOT_STARTED', 'MEDIUM', '看板・サインのデザイン', NULL, 1, 1);

UPDATE tasks SET created_at = '2026-11-23 09:00:00', updated_at = completed_at WHERE id IN (1, 2);

COMMIT;
