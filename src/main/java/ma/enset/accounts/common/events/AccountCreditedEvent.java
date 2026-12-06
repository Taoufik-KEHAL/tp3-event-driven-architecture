package ma.enset.accounts.common.events;

public record AccountCreditedEvent(String accountId, double amount, String currency) {}