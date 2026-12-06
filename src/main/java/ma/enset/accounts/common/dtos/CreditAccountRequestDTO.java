package ma.enset.accounts.common.dtos;

public record CreditAccountRequestDTO(String accountId, double amount, String currency) {}