package ma.enset.accounts.common.events;

import ma.enset.accounts.common.enums.AccountStatus;

public record AccountActivatedEvent(String accountId, AccountStatus status) {}