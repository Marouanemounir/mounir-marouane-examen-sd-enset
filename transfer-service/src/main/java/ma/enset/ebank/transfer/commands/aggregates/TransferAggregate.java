package ma.enset.ebank.transfer.commands.aggregates;

import lombok.NoArgsConstructor;
import ma.enset.ebank.transfer.commands.commands.ChangeTransferStatusCommand;
import ma.enset.ebank.transfer.commands.commands.CreateTransferCommand;
import ma.enset.ebank.transfer.enums.TransferStatus;
import ma.enset.ebank.transfer.enums.TransferType;
import ma.enset.ebank.transfer.events.TransferCreatedEvent;
import ma.enset.ebank.transfer.events.TransferStatusChangedEvent;
import ma.enset.ebank.transfer.exceptions.AmountNotAllowedException;
import ma.enset.ebank.transfer.exceptions.BalanceNotSufficientException;
import ma.enset.ebank.transfer.exceptions.InvalidTransferException;
import ma.enset.ebank.transfer.exceptions.TransitionNotAllowedException;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
@NoArgsConstructor
public class TransferAggregate {
    private static final BigDecimal MIN_AMOUNT = BigDecimal.valueOf(100);

    @AggregateIdentifier
    private String transferId;
    private String beneficiaryId;
    private String sourceRib;
    private BigDecimal amount;
    private TransferType type;
    private TransferStatus status;

    @CommandHandler
    public TransferAggregate(CreateTransferCommand command) {
        if (command.beneficiaryId() == null || command.beneficiaryId().isBlank())
            throw new InvalidTransferException("Le beneficiaire est obligatoire");
        if (command.sourceRib() == null || command.sourceRib().isBlank())
            throw new InvalidTransferException("Le RIB du compte debite est obligatoire");
        if (command.type() == null)
            throw new InvalidTransferException("Le type de virement est obligatoire");
        if (command.amount() == null || command.amount().compareTo(MIN_AMOUNT) <= 0)
            throw new AmountNotAllowedException(command.amount());
        if (!checkBalance(command.sourceRib(), command.amount()))
            throw new BalanceNotSufficientException(command.sourceRib());

        apply(new TransferCreatedEvent(command.id(), command.beneficiaryId(), command.sourceRib(),
                command.amount(), command.description(), Instant.now(), command.type(), TransferStatus.PENDING));
    }

    @EventSourcingHandler
    public void on(TransferCreatedEvent event) {
        this.transferId = event.id();
        this.beneficiaryId = event.beneficiaryId();
        this.sourceRib = event.sourceRib();
        this.amount = event.amount();
        this.type = event.type();
        this.status = event.status();
    }

    @CommandHandler
    public void handle(ChangeTransferStatusCommand command) {
        TransferStatus target = command.targetStatus();
        if (target == null || !status.canTransitionTo(target))
            throw new TransitionNotAllowedException(status, target, null);
        // Un virement instantane est traite immediatement : le client ne peut plus l'annuler
        if (type == TransferType.INSTANT && target == TransferStatus.CANCELED)
            throw new TransitionNotAllowedException(status, target, "un virement instantane ne peut pas etre annule");
        if (target == TransferStatus.REJECTED && (command.reason() == null || command.reason().isBlank()))
            throw new InvalidTransferException("Le motif du rejet est obligatoire");

        apply(new TransferStatusChangedEvent(transferId, status, target, command.reason(), Instant.now()));
    }

    @EventSourcingHandler
    public void on(TransferStatusChangedEvent event) {
        this.status = event.newStatus();
    }

    /**
     * Simule l'appel au service des comptes pour connaitre le solde du compte debite (POC).
     * Quelques comptes de demonstration ont un solde fixe, les autres disposent de 50 000 DH.
     */
    private boolean checkBalance(String rib, BigDecimal requestedAmount) {
        Map<String, BigDecimal> demoBalances = Map.of(
                "007780000123456789012396", BigDecimal.valueOf(20_000),
                "181000000098765432109894", BigDecimal.valueOf(500));
        BigDecimal balance = demoBalances.getOrDefault(rib, BigDecimal.valueOf(50_000));
        return balance.compareTo(requestedAmount) >= 0;
    }
}
