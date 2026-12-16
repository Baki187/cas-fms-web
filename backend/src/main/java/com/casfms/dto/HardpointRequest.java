package com.casfms.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** İstasyon (REQ-INV-04). posX/Y/Z: 3D modeldeki konum. */
public record HardpointRequest(
    @NotNull(message = "İstasyon numarası zorunludur")
    @Positive(message = "İstasyon numarası 0'dan büyük olmalıdır")
    Integer stationNo,

    @NotNull(message = "Azami yük zorunludur")
    @Positive(message = "Azami yük 0'dan büyük olmalıdır")
    Double maxLoadLb,

    @NotNull(message = "X konumu zorunludur")
    Double posX,

    @NotNull(message = "Y konumu zorunludur")
    Double posY,

    @NotNull(message = "Z konumu zorunludur")
    Double posZ
) {
}
