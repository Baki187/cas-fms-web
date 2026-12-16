package com.casfms.calc;

/** Hesaplama motorunun sabitleri (gereksinimler.md Bölüm 4). */
public final class CalcConstants {

    /** REQ-CALC-03: her drag index puanının yakıt akışına oransal etkisi. */
    public static final double DRAG_FACTOR = 0.005;

    /** REQ-CALC-07: rezerv yakıtın sefer yakıtına oranı. */
    public static final double RESERVE_RATIO = 0.10;

    /** REQ-CALC-07: rezerv yakıtın alt sınırı. */
    public static final double MIN_RESERVE_LB = 800;

    /** REQ-CALC-10: joker yakıtın bingo yakıta eklenen payı. */
    public static final double JOKER_MARGIN_LB = 1000;

    /** REQ-CALC-04: dünya yarıçapı. */
    public static final double EARTH_RADIUS_NM = 3440.065;

    private CalcConstants() {
    }
}
