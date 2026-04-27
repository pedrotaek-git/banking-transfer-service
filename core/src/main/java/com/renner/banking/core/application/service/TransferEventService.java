package com.renner.banking.core.application.service;

import com.renner.banking.core.domain.entity.TransferEvent;
import com.renner.banking.core.domain.entity.TransferEventType;
import com.renner.banking.core.domain.repository.TransferEventRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferEventService {

    private final TransferEventRepository transferEventRepository;

    public TransferEventService(TransferEventRepository transferEventRepository) {
        this.transferEventRepository = transferEventRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void register(
        Long transferId,
        Long fromAccountId,
        Long toAccountId,
        BigDecimal amount,
        TransferEventType eventType,
        String eventCode
    ) {
        transferEventRepository.save(
            new TransferEvent(
                transferId,
                fromAccountId,
                toAccountId,
                amount,
                eventType,
                eventCode
            )
        );
    }
}
