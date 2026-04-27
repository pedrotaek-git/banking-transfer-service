package com.renner.banking.core.domain.repository;

import com.renner.banking.core.domain.entity.TransferEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransferEventRepository extends JpaRepository<TransferEvent, Long> {
    List<TransferEvent> findAllByOrderByCreatedAtDesc();

    List<TransferEvent> findByFromAccountIdOrToAccountIdOrderByCreatedAtDesc(Long fromAccountId, Long toAccountId);
}
