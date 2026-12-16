package com.casfms.route;

import java.util.List;

/** Ardışık iki rota noktası arasındaki yol. {@code path}, {@code from} ile başlar, {@code to} ile biter. */
public record RouteLeg(GeoPoint from, GeoPoint to, List<GeoPoint> path, double lengthNm) {
}
