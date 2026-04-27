package com.renner.banking.app;

import com.renner.banking.app.config.AppNotificationProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.retry.annotation.EnableRetry;

@SpringBootApplication(scanBasePackages = "com.renner.banking")
@EnableConfigurationProperties(AppNotificationProperties.class)
@EntityScan(basePackages = "com.renner.banking.core.domain.entity")
@EnableJpaRepositories(basePackages = "com.renner.banking.core.domain.repository")
@EnableRetry
public class BankingTransferApplication {

    public static void main(String[] args) {
        SpringApplication.run(BankingTransferApplication.class, args);
    }
}
