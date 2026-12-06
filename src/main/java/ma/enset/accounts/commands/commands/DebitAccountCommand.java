package ma.enset.accounts.commands.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record DebitAccountCommand(@TargetAggregateIdentifier String accountId,
                                  double amount, String currency) {}