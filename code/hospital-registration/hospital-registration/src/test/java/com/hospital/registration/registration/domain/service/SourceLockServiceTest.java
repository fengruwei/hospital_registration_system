package com.hospital.registration.registration.domain.service;

import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.registration.domain.repository.SourceLockRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 号源锁定领域服务测试。
 */
@ExtendWith(MockitoExtension.class)
class SourceLockServiceTest {

    @Mock
    private SourceLockRepository sourceLockRepository;

    @InjectMocks
    private SourceLockService sourceLockService;

    @Test
    @DisplayName("号源充足时返回具体号源 ID")
    void lock_success() {
        when(sourceLockRepository.lockOneAvailable(1L)).thenReturn(Optional.of(100L));

        assertEquals(100L, sourceLockService.lock(1L));
    }

    @Test
    @DisplayName("仓储无可用号源时拒绝")
    void lock_rejectsWhenRepositoryEmpty() {
        when(sourceLockRepository.lockOneAvailable(1L)).thenReturn(Optional.empty());

        assertThrows(BizException.class, () -> sourceLockService.lock(1L));
    }

    @Test
    @DisplayName("释放号源时委托仓储")
    void release_delegatesToRepository() {
        sourceLockService.release(1L, 100L);

        verify(sourceLockRepository).release(1L, 100L);
    }

    @Test
    @DisplayName("确认占用号源时委托仓储")
    void occupy_delegatesToRepository() {
        sourceLockService.occupy(1L, 100L);

        verify(sourceLockRepository).occupy(1L, 100L);
    }

    @Test
    @DisplayName("停诊失效号源时委托仓储")
    void invalidate_delegatesToRepository() {
        sourceLockService.invalidate(1L, 100L);

        verify(sourceLockRepository).invalidate(1L, 100L);
    }
}
