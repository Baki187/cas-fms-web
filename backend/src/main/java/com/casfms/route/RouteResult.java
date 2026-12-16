package com.casfms.route;

import java.util.List;

/** Rota sonucu. Rota bulunamazsa {@code legs} boş, {@code totalLengthNm} sıfırdır. */
public record RouteResult(boolean found, List<RouteLeg> legs, double totalLengthNm, RouteFailure failure) {
}
