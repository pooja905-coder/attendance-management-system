-- OPTIONAL: sample subjects only (contains no users or passwords).
-- Demo users/attendance are created by the app when SAMPLE_USER_PASSWORD is set (see README.md).
-- Safe to run more than once.
INSERT INTO subjects (code, name, department, semester, credits) VALUES
  ('CS101', 'Data Structures',   'Computer Science', 3, 4),
  ('CS102', 'Database Systems',  'Computer Science', 3, 4),
  ('CS103', 'Operating Systems', 'Computer Science', 3, 3),
  ('CS104', 'Web Technologies',  'Computer Science', 3, 3)
ON CONFLICT (code) DO NOTHING;
