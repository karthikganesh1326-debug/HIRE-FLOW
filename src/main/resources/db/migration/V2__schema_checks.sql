ALTER TABLE users ADD COLUMN version_key INT NOT NULL DEFAULT 0;
ALTER TABLE candidates ADD COLUMN version_key INT NOT NULL DEFAULT 0;
ALTER TABLE interviews ADD COLUMN version_key INT NOT NULL DEFAULT 0;
ALTER TABLE assigned_interviewers ADD COLUMN version_key INT NOT NULL DEFAULT 0;
ALTER TABLE sections ADD COLUMN version_key INT NOT NULL DEFAULT 0,
  ADD CONSTRAINT chk_sections_duration CHECK (duration BETWEEN 0 AND 300),
  ADD CONSTRAINT chk_sections_question_count CHECK (question_count BETWEEN 0 AND 100),
  ADD CONSTRAINT chk_sections_order CHECK (section_order >= 0);

ALTER TABLE interview_questions ADD COLUMN version_key INT NOT NULL DEFAULT 0;
ALTER TABLE notifications ADD COLUMN version_key INT NOT NULL DEFAULT 0,
  ADD CONSTRAINT chk_notifications_type CHECK (type IN ('candidate','interview','interviewer','general')),
  ADD CONSTRAINT chk_notifications_priority CHECK (priority IN ('low','medium','high'));
