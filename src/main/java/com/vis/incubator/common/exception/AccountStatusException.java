package com.vis.incubator.common.exception;

import com.vis.incubator.modules.user.model.AccountStatus;
import org.springframework.http.HttpStatus;

public class AccountStatusException extends AppException {
    private final AccountStatus accountStatus;

    public AccountStatusException(String message, AccountStatus accountStatus) {
        super(message, HttpStatus.FORBIDDEN);
        this.accountStatus = accountStatus;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }
}
