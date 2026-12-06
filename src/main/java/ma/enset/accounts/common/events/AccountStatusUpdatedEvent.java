package ma.enset.accounts.common.events;

import ma.enset.accounts.common.enums.AccountStatus;

public record AccountStatusUpdatedEvent(String accountId, AccountStatus fromStatus,
                                        AccountStatus toStatus) {}
