package ma.enset.accounts.common.events;

public record AccountDebitedEvent(String accountId, double amount, String currency) {}