package com.hospital.registration.visit.application;

import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.visit.domain.entity.VisitRecord;
import com.hospital.registration.visit.domain.repository.VisitRecordRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VisitApplicationServiceTest {

    @Mock
    private VisitRecordRepository visitRecordRepository;

    @InjectMocks
    private VisitApplicationService service;

    @Test
    @DisplayName("首次登记保存完整就诊记录")
    void record_savesVisitRecord() {
        when(visitRecordRepository.countByRegistrationId(10L)).thenReturn(0L);

        service.record(10L, 20L, 30L, "上呼吸道感染", "对症治疗");

        ArgumentCaptor<VisitRecord> captor = ArgumentCaptor.forClass(VisitRecord.class);
        verify(visitRecordRepository).save(captor.capture());
        VisitRecord saved = captor.getValue();
        assertEquals(10L, saved.getRegistrationId());
        assertEquals(20L, saved.getPatientId());
        assertEquals(30L, saved.getDoctorId());
        assertEquals("上呼吸道感染", saved.getDiagnosis());
        assertEquals("对症治疗", saved.getPrescription());
        assertNotNull(saved.getVisitTime());
    }

    @Test
    @DisplayName("同一挂号单重复登记返回 409")
    void record_existingRecordThrowsConflict() {
        when(visitRecordRepository.countByRegistrationId(10L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> service.record(10L, 20L, 30L, "诊断", "处方"));

        assertEquals(409, exception.getCode());
    }

    @Test
    @DisplayName("分页查询委托仓储并返回结果")
    void page_delegatesToRepository() {
        PageResult<VisitRecord> expected = PageResult.of(List.of(new VisitRecord()), 1L, 1L, 10L);
        when(visitRecordRepository.page(1L, 10L, 20L, 30L)).thenReturn(expected);

        PageResult<VisitRecord> actual = service.page(1L, 10L, 20L, 30L);

        assertEquals(expected, actual);
        verify(visitRecordRepository).page(1L, 10L, 20L, 30L);
    }
}
