package com.casfms.route;

/** Rotanın neden bulunamadığı. */
public enum RouteFailure {
    NONE(""),
    POINT_IN_ZONE("Rota noktası kısıtlı bölgenin içinde"),
    NO_PATH("Kısıtlı bölgelerden kaçınan rota bulunamadı");

    private final String message;

    RouteFailure(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
