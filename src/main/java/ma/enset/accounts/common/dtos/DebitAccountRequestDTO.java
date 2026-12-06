package ma.enset.accounts.common.dtos;

public record DebitAccountRequestDTO(String accountId, double amount, String currency) {}