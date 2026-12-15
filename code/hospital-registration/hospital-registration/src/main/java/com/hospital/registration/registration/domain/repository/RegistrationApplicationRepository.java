package com.hospital.registration.registration.domain.repository;

import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.registration.domain.entity.Payment;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.schedule.domain.entity.Schedule;

import java.util.List;

/**
 * 挂号核心用例仓储。
 */
public interface RegistrationApplicationRepository {

    Schedule findSchedule(Long scheduleId);

    Registration findRegistration(Long registrationId);

    Registration findRegistrationByOrderNo(String orderNo);

    Registration findRegistrationByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    Registration findActiveByUserIdAndScheduleId(
            Long userId, Long scheduleId, List<Integer> activeStatuses);

    void insertRegistration(Registration registration);

    void updateRegistrationWithVersion(Registration registration);

    Payment findPaymentByOutTradeNo(String outTradeNo);

    Payment findPaymentByRegistrationId(Long registrationId);

    void insertPayment(Payment payment);

    void updatePayment(Payment payment);

    List<Registration> findPendingBySchedule(Long scheduleId, List<Integer> statuses);

    PageResult<Registration> page(long pageNum, long pageSize, Integer status);
}
