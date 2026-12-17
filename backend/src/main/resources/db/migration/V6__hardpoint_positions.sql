-- İstasyon konumları: 3D hangardaki yükün askı noktası (yalnızca pos_x, pos_y, pos_z güncellenir).
-- Koordinatlar frontend/public/models/*.glb ile aynı sistemde, metre:
--   +X burun, +Y yukarı, +Z sağ kanat. İstasyon 1 sol kanadın en dışındadır.
-- Değerler model geometrisinden (kanat / ray / pylon alt yüzeyi) ölçülmüştür.

-- F-16C ve F-16D (f16.glb)
UPDATE hardpoint h
SET pos_x = v.x, pos_y = v.y, pos_z = v.z
FROM (VALUES
    (1, -2.2, 1.87, -4.62),
    (2, -1.8, 1.55, -3.95),
    (3, -1.3, 1.54, -3.00),
    (4, -1.5, 1.89, -1.95),
    (5, -0.8, 1.04,  0.00),
    (6, -1.5, 1.89,  1.95),
    (7, -1.3, 1.54,  3.00),
    (8, -1.8, 1.55,  3.95),
    (9, -2.2, 1.87,  4.62)
) AS v(station_no, x, y, z), aircraft_type t
WHERE h.aircraft_type_id = t.id
  AND h.station_no = v.station_no
  AND t.name IN ('F-16C Blok 50', 'F-16D Blok 40');

-- F-4E 2020 (f4e.glb)
UPDATE hardpoint h
SET pos_x = v.x, pos_y = v.y, pos_z = v.z
FROM (VALUES
    (1, -1.5, 1.23, -3.67),
    (2,  0.1, 1.05, -2.27),
    (3, -0.5, 1.50,  0.00),
    (4,  0.1, 1.05,  2.27),
    (5, -1.5, 1.23,  3.67)
) AS v(station_no, x, y, z), aircraft_type t
WHERE h.aircraft_type_id = t.id
  AND h.station_no = v.station_no
  AND t.name = 'F-4E 2020';
