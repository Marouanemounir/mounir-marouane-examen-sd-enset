package ma.enset.ebank.beneficiary;

import ma.enset.ebank.beneficiary.commands.aggregates.BeneficiaryAggregate;
import ma.enset.ebank.beneficiary.commands.commands.CreateBeneficiaryCommand;
import ma.enset.ebank.beneficiary.commands.commands.DeleteBeneficiaryCommand;
import ma.enset.ebank.beneficiary.commands.commands.UpdateBeneficiaryCommand;
import ma.enset.ebank.beneficiary.events.BeneficiaryCreatedEvent;
import ma.enset.ebank.beneficiary.events.BeneficiaryDeletedEvent;
import ma.enset.ebank.beneficiary.events.BeneficiaryUpdatedEvent;
import ma.enset.ebank.beneficiary.exceptions.InvalidBeneficiaryException;
import ma.enset.ebank.beneficiary.exceptions.InvalidRibException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static ma.enset.ebank.beneficiary.enums.PersonType.MORAL;
import static ma.enset.ebank.beneficiary.enums.PersonType.PHYSICAL;

class BeneficiaryAggregateTest {
    private static final String VALID_RIB = "007780000123456789012396";
    private static final String OTHER_VALID_RIB = "181000000098765432109894";
    private AggregateTestFixture<BeneficiaryAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(BeneficiaryAggregate.class);
    }

    @Test
    void shouldCreateBeneficiaryWhenRibIsValid() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("B1", "Marouane", "Mounir", VALID_RIB, PHYSICAL))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new BeneficiaryCreatedEvent("B1", "Marouane", "Mounir", VALID_RIB, PHYSICAL));
    }

    @Test
    void shouldRejectBeneficiaryWhenRibKeyIsWrong() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("B1", "Marouane", "Mounir", "007780000123456789012300", PHYSICAL))
                .expectException(InvalidRibException.class)
                .expectNoEvents();
    }

    @Test
    void shouldRejectBeneficiaryWhenRibHasWrongFormat() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("B1", "Marouane", "Mounir", "FR7612345", PHYSICAL))
                .expectException(InvalidRibException.class);
    }

    @Test
    void shouldRequireFirstNameForPhysicalPerson() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("B1", "", "Mounir", VALID_RIB, PHYSICAL))
                .expectException(InvalidBeneficiaryException.class);
    }

    @Test
    void shouldAcceptMoralPersonWithoutFirstName() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiaryCommand("B2", null, "ENSET SARL", VALID_RIB, MORAL))
                .expectEvents(new BeneficiaryCreatedEvent("B2", null, "ENSET SARL", VALID_RIB, MORAL));
    }

    @Test
    void shouldUpdateBeneficiary() {
        fixture.given(new BeneficiaryCreatedEvent("B1", "Marouane", "Mounir", VALID_RIB, PHYSICAL))
                .when(new UpdateBeneficiaryCommand("B1", "Marouane", "Mounir", OTHER_VALID_RIB, PHYSICAL))
                .expectEvents(new BeneficiaryUpdatedEvent("B1", "Marouane", "Mounir", OTHER_VALID_RIB, PHYSICAL));
    }

    @Test
    void shouldDeleteBeneficiary() {
        fixture.given(new BeneficiaryCreatedEvent("B1", "Marouane", "Mounir", VALID_RIB, PHYSICAL))
                .when(new DeleteBeneficiaryCommand("B1"))
                .expectEvents(new BeneficiaryDeletedEvent("B1"))
                .expectMarkedDeleted();
    }
}
