package ma.enset.accounts.common.events;

import ma.enset.accounts.common.enums.AccountStatus;

public record AccountCreatedEvent(String accountId, double initialBalance,
                                  String currency, AccountStatus status) {}