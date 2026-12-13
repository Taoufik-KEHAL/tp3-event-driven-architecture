package ma.enset.accounts.common.dtos;

import ma.enset.accounts.query.entities.Account;
import ma.enset.accounts.query.entities.AccountOperation;

import java.util.List;

public record AccountStatementResponseDTO(Account account, List<AccountOperation> operations) {}