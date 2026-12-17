package com.casfms.dto;

import java.util.List;

/** Yükleme kalemi listesi taşıyan istekler; {@link UniqueHardpoints} bu arayüzü üzerinden kontrol eder. */
public interface HasLoadoutItems {

    List<LoadoutItemRequest> items();
}
