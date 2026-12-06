package ma.enset.accounts.commands.commands;

import ma.enset.accounts.common.enums.AccountStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record UpdateAccountStatusCommand(@TargetAggregateIdentifier String accountId,
                                         AccountStatus status) {}