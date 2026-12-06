package ma.enset.accounts.commands.commands;


public record AddAccountCommand(String id, double initialBalance, String currency) {}