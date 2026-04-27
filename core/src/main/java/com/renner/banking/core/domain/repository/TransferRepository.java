package com.renner.banking.core.domain.repository;

import com.renner.banking.core.domain.entity.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransferRepository extends JpaRepository<Transfer, Long> {
}
