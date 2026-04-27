package com.renner.banking.core.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.renner.banking.core.application.dto.TransferCommand;
import com.renner.banking.core.application.service.TransferService;
import com.renner.banking.core.domain.entity.Account;
import com.renner.banking.core.domain.entity.Transfer;
import com.renner.banking.core.domain.entity.TransferEventType;
import com.renner.banking.core.domain.exception.BusinessException;
import com.renner.banking.core.domain.port.NotificationPort;
import com.renner.banking.core.domain.repository.AccountRepository;
import com.renner.banking.core.domain.repository.TransferEventRepository;
import com.renner.banking.core.domain.repository.TransferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

@SpringBootTest(classes = TransferFlowIntegrationTest.TestApplication.class)
@ActiveProfiles("test")
@Testcontainers
class TransferFlowIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
        .withDatabaseName("banking_db")
        .withUsername("banking_user")
        .withPassword("banking_pass");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransferRepository transferRepository;

    @Autowired
    private TransferEventRepository transferEventRepository;

    @Autowired
    private TransferService transferService;

    @MockitoBean
    private NotificationPort notificationPort;

    @BeforeEach
    void clearData() {
        transferEventRepository.deleteAll();
        transferRepository.deleteAll();
        accountRepository.deleteAll();
    }

    @Test
    void shouldPersistTransferAndUpdateBalances() {
        Account source = accountRepository.save(new Account("Conta A", new BigDecimal("150.00")));
        Account destination = accountRepository.save(new Account("Conta B", new BigDecimal("90.00")));

        Transfer transfer = transferService.transfer(new TransferCommand(source.getId(), destination.getId(), new BigDecimal("50.00")));

        Account sourceReloaded = accountRepository.findById(source.getId()).orElseThrow();
        Account destinationReloaded = accountRepository.findById(destination.getId()).orElseThrow();

        assertThat(transfer.getId()).isNotNull();
        assertThat(sourceReloaded.getBalance()).isEqualByComparingTo("100.00");
        assertThat(destinationReloaded.getBalance()).isEqualByComparingTo("140.00");
        assertThat(transferEventRepository.findAll()).hasSize(1);
        assertThat(transferEventRepository.findAll().getFirst().getEventType()).isEqualTo(TransferEventType.SUCCESS);
    }

    @Test
    void shouldPersistFailureEventWhenInsufficientBalance() {
        Account source = accountRepository.save(new Account("Conta A", new BigDecimal("10.00")));
        Account destination = accountRepository.save(new Account("Conta B", new BigDecimal("90.00")));

        assertThatThrownBy(() -> transferService.transfer(
            new TransferCommand(source.getId(), destination.getId(), new BigDecimal("100.00"))
        ))
            .isInstanceOf(BusinessException.class)
            .hasMessage("error.transfer.insufficientBalance");

        assertThat(transferEventRepository.findAll()).hasSize(1);
        assertThat(transferEventRepository.findAll().getFirst().getEventType()).isEqualTo(TransferEventType.FAILURE);
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @ComponentScan(basePackages = "com.renner.banking.core")
    @EntityScan(basePackages = "com.renner.banking.core.domain.entity")
    @EnableJpaRepositories(basePackages = "com.renner.banking.core.domain.repository")
    static class TestApplication {
    }
}
