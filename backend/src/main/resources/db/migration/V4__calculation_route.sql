-- 2D: hesap kaydının rota ve tekrar gösterim için gereken alanları (REQ-CALC-12, REQ-ROUTE-04)

-- Bulunan (veya bulunamadıysa düz çizgi) rota; Jackson ile yazılan JSON:
-- [{"from":{"lat":..,"lon":..},"to":{...},"lengthNm":..,"path":[{"lat":..,"lon":..}, ...]}, ...]
ALTER TABLE fuel_calculation ADD COLUMN route_path_json TEXT;

-- Hesaptaki yer hızı (seyir hızı − rüzgâr); uçak tipi sonradan değişse de kayıt aynı kalır
ALTER TABLE fuel_calculation ADD COLUMN ground_speed_kt DOUBLE PRECISION;

-- Rota neden bulunamadı: NONE / POINT_IN_ZONE / NO_PATH
ALTER TABLE fuel_calculation ADD COLUMN route_failure VARCHAR(20);
ALTER TABLE fuel_calculation ADD CONSTRAINT ck_fuel_calculation_route_failure
    CHECK (route_failure IN ('NONE', 'POINT_IN_ZONE', 'NO_PATH'));
