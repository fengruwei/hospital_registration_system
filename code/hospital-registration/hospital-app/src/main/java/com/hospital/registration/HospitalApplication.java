package com.hospital.registration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 医院挂号管理系统启动类。
 * <p>启用定时任务（C3 复杂度），组件扫描覆盖所有业务模块。</p>
 */
@SpringBootApplication(scanBasePackages = "com.hospital.registration")
@EnableScheduling
public class HospitalApplication {

    public static void main(String[] args) {
        SpringApplication.run(HospitalApplication.class, args);
    }
}
