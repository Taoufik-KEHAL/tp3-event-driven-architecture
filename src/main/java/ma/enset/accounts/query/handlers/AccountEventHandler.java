package ma.enset.accounts.query.handlers;

import ma.enset.accounts.common.enums.OperationType;
import ma.enset.accounts.common.events.*;
import ma.enset.accounts.query.entities.Account;
import ma.enset.accounts.query.entities.AccountOperation;
import ma.enset.accounts.query.queries.WatchEventQuery;
import ma.enset.accounts.query.repositories.AccountOperationRepository;
import ma.enset.accounts.query.repositories.AccountRepository;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class AccountEventHandler {

    private final AccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;
    private QueryUpdateEmitter queryUpdateEmitter;
    public AccountEventHandler(AccountRepository accountRepository,
                               AccountOperationRepository operationRepository, QueryUpdateEmitter queryUpdateEmitter) {
        this.accountRepository = accountRepository;
        this.operationRepository = operationRepository;
        this.queryUpdateEmitter = queryUpdateEmitter;
        this.queryUpdateEmitter = queryUpdateEmitter;
    }

    @EventHandler
    public void on(AccountCreatedEvent event, @Timestamp Instant timestamp) {
        accountRepository.save(Account.builder()
                .id(event.accountId())
                .balance(event.initialBalance())
                .currency(event.currency())
                .status(event.status())
                .createdAt(timestamp)
                .build());
    }

    @EventHandler
    public void on(AccountActivatedEvent event) {
        Account account = accountRepository.findById(event.accountId()).orElseThrow();
        account.setStatus(event.status());
        accountRepository.save(account);
    }

    @EventHandler
    public void on(AccountCreditedEvent event, @Timestamp Instant timestamp) {
        Account account = accountRepository.findById(event.accountId()).orElseThrow();
        account.setBalance(account.getBalance() + event.amount());
        accountRepository.save(account);
        AccountOperation operation= operationRepository.save(AccountOperation.builder()
                .date(timestamp).amount(event.amount()).currency(event.currency())
                .type(OperationType.CREDIT).account(account)
                .build());
        queryUpdateEmitter.emit(WatchEventQuery.class,
                query -> query.accountId().equals(event.accountId()),
                operation);
    }

    @EventHandler
    public void on(AccountDebitedEvent event, @Timestamp Instant timestamp) {
        Account account = accountRepository.findById(event.accountId()).orElseThrow();
        account.setBalance(account.getBalance() - event.amount());
        accountRepository.save(account);
        AccountOperation operation= operationRepository.save(AccountOperation.builder()
                .date(timestamp).amount(event.amount()).currency(event.currency())
                .type(OperationType.DEBIT).account(account)
                .build());
        queryUpdateEmitter.emit(WatchEventQuery.class,
                query -> query.accountId().equals(event.accountId()),
                operation);
    }

    @EventHandler
    public void on(AccountStatusUpdatedEvent event) {
        Account account = accountRepository.findById(event.accountId()).orElseThrow();
        account.setStatus(event.toStatus());
        accountRepository.save(account);
    }
}