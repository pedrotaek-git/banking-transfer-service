package com.renner.banking.core.domain.port;

import com.renner.banking.core.application.dto.TransferNotificationContext;

public interface NotificationPort {

    void notifyTransferSuccess(TransferNotificationContext context);
}
