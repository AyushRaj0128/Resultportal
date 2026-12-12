INSERT INTO grade_scheme (letter, min_percent, max_percent, grade_points, is_pass) VALUES
('O',  90.00, 100.00, 10.0, TRUE),
('A+', 80.00,  89.99,  9.0, TRUE),
('A',  70.00,  79.99,  8.0, TRUE),
('B+', 60.00,  69.99,  7.0, TRUE),
('B',  50.00,  59.99,  6.0, TRUE),
('C',  40.00,  49.99,  5.0, TRUE),
('F',   0.00,  39.99,  0.0, FALSE);

INSERT INTO app_settings (setting_key, setting_value) VALUES
('attendance.min_percent', '75'),
('attendance.detain_on_shortage', 'false'),
('attendance.edit_window_days', '7'),
('pass.min_overall_percent', '40'),
('pass.min_final_exam_percent', '35'),
('institution.name', 'Demo Institute of Technology');
