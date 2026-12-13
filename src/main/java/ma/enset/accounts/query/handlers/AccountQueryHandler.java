package ma.enset.accounts.query.handlers;

import ma.enset.accounts.common.dtos.AccountStatementResponseDTO;
import ma.enset.accounts.query.entities.Account;
import ma.enset.accounts.query.entities.AccountOperation;
import ma.enset.accounts.query.queries.GetAccountStatementQuery;
import ma.enset.accounts.query.queries.GetAllAccountsQuery;
import ma.enset.accounts.query.queries.WatchEventQuery;
import ma.enset.accounts.query.repositories.AccountOperationRepository;
import ma.enset.accounts.query.repositories.AccountRepository;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AccountQueryHandler {

    private final AccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;

    public AccountQueryHandler(AccountRepository accountRepository,
                               AccountOperationRepository operationRepository) {
        this.accountRepository = accountRepository;
        this.operationRepository = operationRepository;
    }

    @QueryHandler
    public List<Account> on(GetAllAccountsQuery query) {
        return accountRepository.findAll();
    }

    @QueryHandler
    public AccountStatementResponseDTO on(GetAccountStatementQuery query) {
        Account account = accountRepository.findById(query.accountId()).orElseThrow();
        return new AccountStatementResponseDTO(account,
                operationRepository.findByAccountIdOrderByDateAsc(query.accountId()));
    }

    @QueryHandler
    public List<AccountOperation> on(WatchEventQuery query) {
        return operationRepository.findByAccountIdOrderByDateAsc(query.accountId());
    }
}