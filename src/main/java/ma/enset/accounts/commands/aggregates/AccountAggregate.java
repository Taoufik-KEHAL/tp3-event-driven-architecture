package ma.enset.accounts.commands.aggregates;

import ma.enset.accounts.commands.commands.AddAccountCommand;
import ma.enset.accounts.commands.commands.CreditAccountCommand;
import ma.enset.accounts.commands.commands.DebitAccountCommand;
import ma.enset.accounts.commands.commands.UpdateAccountStatusCommand;
import ma.enset.accounts.common.enums.AccountStatus;
import ma.enset.accounts.common.events.AccountActivatedEvent;
import ma.enset.accounts.common.events.AccountCreatedEvent;
import ma.enset.accounts.common.events.AccountCreditedEvent;
import ma.enset.accounts.common.events.AccountDebitedEvent;
import ma.enset.accounts.common.events.AccountStatusUpdatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
public class AccountAggregate {

    @AggregateIdentifier
    private String accountId;
    private double balance;
    private String currency;
    private AccountStatus status;

    // Exigé par Axon : il crée un agrégat vide, puis rejoue les événements dessus
    public AccountAggregate() {
    }

    // ---------- Création ----------

    @CommandHandler
    public AccountAggregate(AddAccountCommand command) {
        if (command.initialBalance() < 0) {
            throw new IllegalArgumentException("Le solde initial ne peut pas être négatif");
        }
        // Une commande peut produire plusieurs événements : création puis activation
        AggregateLifecycle.apply(new AccountCreatedEvent(
                command.id(), command.initialBalance(), command.currency(), AccountStatus.CREATED));
        AggregateLifecycle.apply(new AccountActivatedEvent(command.id(), AccountStatus.ACTIVATED));
    }

    @EventSourcingHandler
    public void on(AccountCreatedEvent event) {
        this.accountId = event.accountId();
        this.balance = event.initialBalance();
        this.currency = event.currency();
        this.status = event.status();
    }

    @EventSourcingHandler
    public void on(AccountActivatedEvent event) {
        this.status = event.status();
    }

    // ---------- Crédit ----------

    @CommandHandler
    public void handle(CreditAccountCommand command) {
        if (status != AccountStatus.ACTIVATED) {
            throw new IllegalStateException("Le compte " + accountId + " n'est pas activé");
        }
        if (command.amount() <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif");
        }
        AggregateLifecycle.apply(new AccountCreditedEvent(
                command.accountId(), command.amount(), command.currency()));
    }

    @EventSourcingHandler
    public void on(AccountCreditedEvent event) {
        this.balance += event.amount();
    }

    // ---------- Débit ----------

    @CommandHandler
    public void handle(DebitAccountCommand command) {
        if (status != AccountStatus.ACTIVATED) {
            throw new IllegalStateException("Le compte " + accountId + " n'est pas activé");
        }
        if (command.amount() <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif");
        }
        if (balance < command.amount()) {
            throw new IllegalStateException("Solde insuffisant : " + balance);
        }
        AggregateLifecycle.apply(new AccountDebitedEvent(
                command.accountId(), command.amount(), command.currency()));
    }

    @EventSourcingHandler
    public void on(AccountDebitedEvent event) {
        this.balance -= event.amount();
    }

    // ---------- Changement de statut ----------

    @CommandHandler
    public void handle(UpdateAccountStatusCommand command) {
        if (command.status() == status) {
            throw new IllegalStateException("Le compte est déjà " + status);
        }
        AggregateLifecycle.apply(new AccountStatusUpdatedEvent(
                command.accountId(), status, command.status()));
    }

    @EventSourcingHandler
    public void on(AccountStatusUpdatedEvent event) {
        this.status = event.toStatus();
    }
}