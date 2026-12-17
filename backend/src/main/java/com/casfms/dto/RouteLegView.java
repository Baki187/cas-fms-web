package com.casfms.dto;

import java.util.List;

/**
 * Çizilecek rota bacağı (REQ-ROUTE-04). fuel_calculation.route_path_json bu kayıtların listesidir:
 * {"from":{"lat","lon"},"to":{"lat","lon"},"lengthNm":..,"path":[{"lat","lon"}, ...]}.
 * Rota bulunamadıysa bacak düz çizgidir: path = [from, to].
 */
public record RouteLegView(Point from, Point to, double lengthNm, List<Point> path) {

    public record Point(double lat, double lon) {
    }
}
