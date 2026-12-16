package com.casfms.calc;

/** Bir istasyona takılan yük. {@code compatible}: mühimmat bu istasyona takılabiliyor mu. */
public record StationLoad(
        int stationNo,
        double maxLoadLb,
        double loadWeightLb,
        double dragIndex,
        boolean compatible) {
}
