package ma.enset.accounts.commands.controllers;

import ma.enset.accounts.commands.commands.AddAccountCommand;
import ma.enset.accounts.commands.commands.CreditAccountCommand;
import ma.enset.accounts.commands.commands.DebitAccountCommand;
import ma.enset.accounts.commands.commands.UpdateAccountStatusCommand;
import ma.enset.accounts.common.dtos.AddNewAccountRequestDTO;
import ma.enset.accounts.common.dtos.CreditAccountRequestDTO;
import ma.enset.accounts.common.dtos.DebitAccountRequestDTO;
import ma.enset.accounts.common.dtos.UpdateAccountStatusRequestDTO;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/commands/accounts")
public class AccountCommandController {

    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    public AccountCommandController(CommandGateway commandGateway, EventStore eventStore) {
        this.commandGateway = commandGateway;
        this.eventStore = eventStore;
    }

    @PostMapping("/add")
    public CompletableFuture<String> addAccount(@RequestBody AddNewAccountRequestDTO request) {
        return commandGateway.send(new AddAccountCommand(
                UUID.randomUUID().toString(), request.initialBalance(), request.currency()));
    }

    @PostMapping("/credit")
    public CompletableFuture<Object> credit(@RequestBody CreditAccountRequestDTO request) {
        return commandGateway.send(new CreditAccountCommand(
                request.accountId(), request.amount(), request.currency()));
    }

    @PostMapping("/debit")
    public CompletableFuture<Object> debit(@RequestBody DebitAccountRequestDTO request) {
        return commandGateway.send(new DebitAccountCommand(
                request.accountId(), request.amount(), request.currency()));
    }

    @PutMapping("/status")
    public CompletableFuture<Object> updateStatus(@RequestBody UpdateAccountStatusRequestDTO request) {
        return commandGateway.send(new UpdateAccountStatusCommand(
                request.accountId(), request.status()));
    }

    // Lire l'Event Store : tout l'historique d'un compte
    @GetMapping("/events/{accountId}")
    public List<Map<String, Object>> events(@PathVariable String accountId) {
        return eventStore.readEvents(accountId).asStream()
                .map(e -> Map.<String, Object>of(
                        "sequence", e.getSequenceNumber(),
                        "type", e.getPayloadType().getSimpleName(),
                        "timestamp", e.getTimestamp().toString(),
                        "payload", e.getPayload()))
                .toList();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleException(Exception e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }
}