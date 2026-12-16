package com.casfms.dto;

import com.casfms.domain.Munition;
import com.casfms.domain.MunitionCategory;

public record MunitionResponse(Long id, String name, MunitionCategory category, double weightLb, double dragIndex,
                               String modelFile) {

    public static MunitionResponse from(Munition m) {
        return new MunitionResponse(m.getId(), m.getName(), m.getCategory(), m.getWeightLb(), m.getDragIndex(),
            m.getModelFile());
    }
}
