package ma.enset.ebank.transfer;

import ma.enset.ebank.transfer.commands.aggregates.TransferAggregate;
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
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Instant;

import static ma.enset.ebank.transfer.enums.TransferStatus.*;
import static org.axonframework.test.matchers.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

class TransferAggregateTest {
    private static final String RIB_20000 = "007780000123456789012396";
    private static final String RIB_500 = "181000000098765432109894";
    private AggregateTestFixture<TransferAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(TransferAggregate.class);
    }

    private CreateTransferCommand create(String rib, double amount, TransferType type) {
        return new CreateTransferCommand("T1", "B1", rib, BigDecimal.valueOf(amount), "Loyer", type);
    }

    private TransferCreatedEvent created(TransferType type) {
        return new TransferCreatedEvent("T1", "B1", RIB_20000, BigDecimal.valueOf(1000), "Loyer",
                Instant.now(), type, PENDING);
    }

    // ---------- Creation ----------

    @Test
    void shouldCreatePendingTransferWhenRulesAreRespected() {
        fixture.givenNoPriorActivity()
                .when(create(RIB_20000, 1000, TransferType.NORMAL))
                .expectSuccessfulHandlerExecution()
                .expectEventsMatching(payloadsMatching(exactSequenceOf(
                        predicate((TransferCreatedEvent e) -> e.id().equals("T1")
                                && e.status() == PENDING
                                && e.amount().compareTo(BigDecimal.valueOf(1000)) == 0
                                && e.date() != null),
                        andNoMore())));
    }

    @Test
    void shouldRejectAmountEqualTo100() {
        fixture.givenNoPriorActivity()
                .when(create(RIB_20000, 100, TransferType.NORMAL))
                .expectException(AmountNotAllowedException.class)
                .expectNoEvents();
    }

    @Test
    void shouldRejectAmountLowerThan100() {
        fixture.givenNoPriorActivity()
                .when(create(RIB_20000, 50, TransferType.NORMAL))
                .expectException(AmountNotAllowedException.class);
    }

    @Test
    void shouldAcceptAmountJustAbove100() {
        fixture.givenNoPriorActivity()
                .when(create(RIB_20000, 100.01, TransferType.NORMAL))
                .expectSuccessfulHandlerExecution();
    }

    @Test
    void shouldRejectWhenBalanceIsNotSufficient() {
        fixture.givenNoPriorActivity()
                .when(create(RIB_500, 600, TransferType.NORMAL))
                .expectException(BalanceNotSufficientException.class)
                .expectNoEvents();
    }

    @Test
    void shouldAcceptAmountEqualToBalance() {
        fixture.givenNoPriorActivity()
                .when(create(RIB_500, 500, TransferType.INSTANT))
                .expectSuccessfulHandlerExecution();
    }

    // ---------- Transitions ----------

    @Test
    void shouldExecutePendingTransfer() {
        fixture.given(created(TransferType.NORMAL))
                .when(new ChangeTransferStatusCommand("T1", EXECUTED, null))
                .expectEventsMatching(payloadsMatching(exactSequenceOf(
                        predicate((TransferStatusChangedEvent e) -> e.previousStatus() == PENDING
                                && e.newStatus() == EXECUTED),
                        andNoMore())));
    }

    @Test
    void shouldRejectPendingTransferWithReason() {
        fixture.given(created(TransferType.NORMAL))
                .when(new ChangeTransferStatusCommand("T1", REJECTED, "Compte bloque"))
                .expectSuccessfulHandlerExecution();
    }

    @Test
    void shouldRequireReasonToReject() {
        fixture.given(created(TransferType.NORMAL))
                .when(new ChangeTransferStatusCommand("T1", REJECTED, " "))
                .expectException(InvalidTransferException.class);
    }

    @Test
    void shouldCancelPendingNormalTransfer() {
        fixture.given(created(TransferType.NORMAL))
                .when(new ChangeTransferStatusCommand("T1", CANCELED, "Erreur de saisie"))
                .expectSuccessfulHandlerExecution();
    }

    @Test
    void shouldNotCancelInstantTransfer() {
        fixture.given(created(TransferType.INSTANT))
                .when(new ChangeTransferStatusCommand("T1", CANCELED, null))
                .expectException(TransitionNotAllowedException.class)
                .expectNoEvents();
    }

    @Test
    void shouldNotGoBackToPending() {
        fixture.given(created(TransferType.NORMAL))
                .when(new ChangeTransferStatusCommand("T1", PENDING, null))
                .expectException(TransitionNotAllowedException.class);
    }

    /** Depuis un etat terminal, aucune transition n'est autorisee, quelle que soit la cible. */
    @ParameterizedTest
    @EnumSource(value = TransferStatus.class, names = {"EXECUTED", "REJECTED", "CANCELED"})
    void terminalStatusesAreFinal(TransferStatus terminal) {
        for (TransferStatus target : TransferStatus.values()) {
            fixture.given(created(TransferType.NORMAL),
                            new TransferStatusChangedEvent("T1", PENDING, terminal, "motif", Instant.now()))
                    .when(new ChangeTransferStatusCommand("T1", target, "motif"))
                    .expectException(TransitionNotAllowedException.class)
                    .expectNoEvents();
        }
    }

    @Test
    void transitionTableMatchesBusinessRules() {
        assertAll(
                () -> assertTrue(PENDING.canTransitionTo(EXECUTED)),
                () -> assertTrue(PENDING.canTransitionTo(REJECTED)),
                () -> assertTrue(PENDING.canTransitionTo(CANCELED)),
                () -> assertFalse(PENDING.canTransitionTo(PENDING)),
                () -> assertTrue(EXECUTED.allowedTransitions().isEmpty()),
                () -> assertTrue(REJECTED.allowedTransitions().isEmpty()),
                () -> assertTrue(CANCELED.allowedTransitions().isEmpty()));
    }
}
