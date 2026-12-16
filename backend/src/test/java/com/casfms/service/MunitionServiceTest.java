package com.casfms.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.casfms.domain.Munition;
import com.casfms.exception.ConflictException;
import com.casfms.repository.HardpointCompatibilityRepository;
import com.casfms.repository.MissionLoadoutRepository;
import com.casfms.repository.MunitionRepository;

@ExtendWith(MockitoExtension.class)
class MunitionServiceTest {

    @Mock private MunitionRepository munitionRepository;
    @Mock private HardpointCompatibilityRepository compatibilityRepository;
    @Mock private MissionLoadoutRepository loadoutRepository;
    @InjectMocks private MunitionService service;

    @Test
    @Tag("REQ-INV-01")
    @DisplayName("REQ-INV-01: Görevde kullanılan mühimmat silinemez, delete hiç çağrılmaz")
    void munitionUsedInMissionIsNotDeleted() {
        when(munitionRepository.findById(5L)).thenReturn(Optional.of(new Munition()));
        when(loadoutRepository.existsByMunitionId(5L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(5L))
            .isInstanceOf(ConflictException.class)
            .hasMessage("Bu mühimmat bir görevde kullanıldığı için silinemez");

        verify(munitionRepository, never()).delete(any(Munition.class));
        verify(munitionRepository, never()).deleteById(anyLong());
        verify(compatibilityRepository, never()).deleteByMunitionId(anyLong());
    }
}
