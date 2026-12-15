-- V3: Başlangıç verisi. TÜM DEĞERLER KURGUSALDIR (bkz. docs/seed-data.md).
-- Yabancı anahtarlar id yerine benzersiz alanlarla (ICAO kodu, ad, kuyruk no) bulunur;
-- böylece id değerlerine bağımlılık olmaz.

-- ---------------------------------------------------------------------------
-- Üsler
-- ---------------------------------------------------------------------------
INSERT INTO air_base (name, icao_code, latitude, longitude) VALUES
    ('Malatya Erhaç', 'LTAT', 38.4353, 38.0909),
    ('Diyarbakır',    'LTCC', 37.8940, 40.2010);

-- ---------------------------------------------------------------------------
-- Filolar
-- ---------------------------------------------------------------------------
INSERT INTO squadron (name, air_base_id)
SELECT v.name, b.id
FROM (VALUES
    ('101. Filo', 'LTAT'),
    ('102. Filo', 'LTAT'),
    ('201. Filo', 'LTCC')
) AS v(name, icao_code)
JOIN air_base b ON b.icao_code = v.icao_code;

-- ---------------------------------------------------------------------------
-- Uçak tipleri: boş ağırlık lb / MTOW lb / iç yakıt lb / taban yakıt akışı lb/saat / seyir hızı kt
-- ---------------------------------------------------------------------------
INSERT INTO aircraft_type (name, category, empty_weight_lb, mtow_lb, internal_fuel_lb,
                           base_fuel_flow_lb_per_hr, cruise_speed_kt, model_file) VALUES
    ('F-16C Blok 50', 'MULTIROLE', 19000, 42000,  7000, 3000, 450, 'f16.glb'),
    ('F-16D Blok 40', 'MULTIROLE', 19600, 42000,  6200, 3100, 440, 'f16.glb'),
    ('F-4E 2020',     'ATTACK',    30000, 61000, 13000, 5500, 420, 'f4e.glb');

-- ---------------------------------------------------------------------------
-- Uçaklar
-- ---------------------------------------------------------------------------
INSERT INTO aircraft (tail_number, aircraft_type_id, squadron_id)
SELECT v.tail_number, t.id, s.id
FROM (VALUES
    ('91-0011', 'F-16C Blok 50', '101. Filo'),
    ('91-0012', 'F-16C Blok 50', '101. Filo'),
    ('92-0021', 'F-16D Blok 40', '102. Filo'),
    ('92-0022', 'F-16D Blok 40', '102. Filo'),
    ('77-0301', 'F-4E 2020',     '201. Filo'),
    ('77-0302', 'F-4E 2020',     '201. Filo')
) AS v(tail_number, type_name, squadron_name)
JOIN aircraft_type t ON t.name = v.type_name
JOIN squadron s      ON s.name = v.squadron_name;

-- ---------------------------------------------------------------------------
-- İstasyonlar: istasyon no / azami yük lb. pos_x/y/z şimdilik 0 (3D model gelince güncellenecek).
-- ---------------------------------------------------------------------------
-- F-16C ve F-16D aynı düzen (9 istasyon)
INSERT INTO hardpoint (aircraft_type_id, station_no, max_load_lb, pos_x, pos_y, pos_z)
SELECT t.id, v.station_no, v.max_load_lb, 0, 0, 0
FROM (VALUES
    (1,  450), (2,  700), (3, 3500), (4, 2500), (5, 2200),
    (6, 2500), (7, 3500), (8,  700), (9,  450)
) AS v(station_no, max_load_lb)
CROSS JOIN aircraft_type t
WHERE t.name IN ('F-16C Blok 50', 'F-16D Blok 40');

-- F-4E 2020 (5 istasyon)
INSERT INTO hardpoint (aircraft_type_id, station_no, max_load_lb, pos_x, pos_y, pos_z)
SELECT t.id, v.station_no, v.max_load_lb, 0, 0, 0
FROM (VALUES
    (1, 3000), (2, 3000), (3, 4000), (4, 3000), (5, 3000)
) AS v(station_no, max_load_lb)
CROSS JOIN aircraft_type t
WHERE t.name = 'F-4E 2020';

-- ---------------------------------------------------------------------------
-- Mühimmatlar: ad / kategori / ağırlık lb / drag index / model dosyası
-- ---------------------------------------------------------------------------
INSERT INTO munition (name, category, weight_lb, drag_index, model_file) VALUES
    ('Mk-82',                  'BOMB',            500,  6, 'mk82.glb'),
    ('Mk-84',                  'BOMB',           2000, 13, 'mk84.glb'),
    ('GBU-12',                 'BOMB',            610,  8, 'gbu12.glb'),
    ('GBU-31',                 'BOMB',           2100, 15, 'gbu31.glb'),
    ('ASELPOD Hedefleme Podu', 'POD',             450,  4, 'aselpod.glb'),
    ('EW Podu',                'POD',             400,  3, 'ewpod.glb'),
    ('Karşı Tedbir Fırlatıcı', 'COUNTERMEASURE',  200,  2, 'cmd.glb'),
    ('AIM-9',                  'OTHER',           190,  2, 'aim9.glb');

-- ---------------------------------------------------------------------------
-- İstasyon uyumluluğu
-- ---------------------------------------------------------------------------
-- F-16C ve F-16D (her biri 22 satır, toplam 44)
INSERT INTO hardpoint_compatibility (hardpoint_id, munition_id)
SELECT h.id, m.id
FROM (VALUES
    (1, 'AIM-9'),
    (9, 'AIM-9'),
    (2, 'AIM-9'), (2, 'Karşı Tedbir Fırlatıcı'),
    (8, 'AIM-9'), (8, 'Karşı Tedbir Fırlatıcı'),
    (3, 'Mk-82'), (3, 'Mk-84'), (3, 'GBU-12'), (3, 'GBU-31'),
    (7, 'Mk-82'), (7, 'Mk-84'), (7, 'GBU-12'), (7, 'GBU-31'),
    (4, 'Mk-82'), (4, 'GBU-12'), (4, 'EW Podu'),
    (6, 'Mk-82'), (6, 'GBU-12'), (6, 'EW Podu'),
    (5, 'ASELPOD Hedefleme Podu'), (5, 'EW Podu')
) AS v(station_no, munition_name)
JOIN aircraft_type t ON t.name IN ('F-16C Blok 50', 'F-16D Blok 40')
JOIN hardpoint h     ON h.aircraft_type_id = t.id AND h.station_no = v.station_no
JOIN munition m      ON m.name = v.munition_name;

-- F-4E 2020 (19 satır)
INSERT INTO hardpoint_compatibility (hardpoint_id, munition_id)
SELECT h.id, m.id
FROM (VALUES
    (1, 'Mk-82'), (1, 'Mk-84'), (1, 'GBU-12'), (1, 'GBU-31'),
    (2, 'Mk-82'), (2, 'Mk-84'), (2, 'GBU-12'), (2, 'GBU-31'),
    (4, 'Mk-82'), (4, 'Mk-84'), (4, 'GBU-12'), (4, 'GBU-31'),
    (5, 'Mk-82'), (5, 'Mk-84'), (5, 'GBU-12'), (5, 'GBU-31'),
    (3, 'ASELPOD Hedefleme Podu'), (3, 'EW Podu'), (3, 'Karşı Tedbir Fırlatıcı')
) AS v(station_no, munition_name)
JOIN aircraft_type t ON t.name = 'F-4E 2020'
JOIN hardpoint h     ON h.aircraft_type_id = t.id AND h.station_no = v.station_no
JOIN munition m      ON m.name = v.munition_name;

-- ---------------------------------------------------------------------------
-- SAM tehdit tipleri: ad / angajman yarıçapı NM
-- ---------------------------------------------------------------------------
INSERT INTO threat_type (name, engagement_radius_nm) VALUES
    ('SA-6',  13),
    ('SA-8',   6),
    ('SA-11', 19),
    ('SA-15',  7);

-- ---------------------------------------------------------------------------
-- Demo kullanıcılar. Hepsinin parolası: Test1234!
-- Hash'ler Spring Security BCryptPasswordEncoder (strength 10) ile üretildi; her kullanıcının tuzu farklıdır.
-- ---------------------------------------------------------------------------
INSERT INTO app_user (service_number, password_hash, full_name, rank, role, active) VALUES
    ('100001', '$2a$10$Cx2lKC/.rhX0qd1fJqFuSO.vkAkpIxyv/SePweybT1JtAQJybpPje', 'Sistem Yöneticisi',   'Yzb.',  'ADMIN',   TRUE),
    ('200001', '$2a$10$PzayGO2yO1GP.MH0RunJiutSe2s.hjhLPwRCssaxyAcNqx8ArMq3.', 'Planlama Subayı Bir', 'Bnb.',  'PLANNER', TRUE),
    ('200002', '$2a$10$r458topB4LLnHLzFYLcl7ekuXosBZQzxWnk22CT6j6S0zAst0UGGa', 'Planlama Subayı İki', 'Yzb.',  'PLANNER', TRUE),
    ('300001', '$2a$10$RjxyWHeYFj7qhKZxtTga6uxy82Vy6djEUW/e6w6L6Sp8MAxfhoW0W', 'Pilot Bir',           'Ütğm.', 'PILOT',   TRUE),
    ('300002', '$2a$10$LNF1fViKIEPTiwCSTSi79OmmXFdtVaQL4TFl0AAdhYQpx93UPw6E6', 'Pilot İki',           'Ütğm.', 'PILOT',   TRUE),
    ('300003', '$2a$10$/D5Wa9uQP9.WDQbtsgPILOmBTdoXzn03xxMFOH7ek6rTianw93lXG', 'Pilot Askıda',        'Ütğm.', 'PILOT',   FALSE);
