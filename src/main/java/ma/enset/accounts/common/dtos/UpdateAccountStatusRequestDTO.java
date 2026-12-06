package ma.enset.accounts.common.dtos;

import ma.enset.accounts.common.enums.AccountStatus;

public record UpdateAccountStatusRequestDTO(String accountId, AccountStatus status) {}