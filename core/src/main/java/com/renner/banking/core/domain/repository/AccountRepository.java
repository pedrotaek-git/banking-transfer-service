package com.renner.banking.core.domain.repository;

import com.renner.banking.core.domain.entity.Account;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {
    List<Account> findByOwnerUsername(String ownerUsername);
}
