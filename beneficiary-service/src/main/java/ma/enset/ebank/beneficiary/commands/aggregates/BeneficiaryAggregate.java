package ma.enset.ebank.beneficiary.commands.aggregates;

import lombok.NoArgsConstructor;
import ma.enset.ebank.beneficiary.commands.commands.CreateBeneficiaryCommand;
import ma.enset.ebank.beneficiary.commands.commands.DeleteBeneficiaryCommand;
import ma.enset.ebank.beneficiary.commands.commands.UpdateBeneficiaryCommand;
import ma.enset.ebank.beneficiary.enums.PersonType;
import ma.enset.ebank.beneficiary.events.BeneficiaryCreatedEvent;
import ma.enset.ebank.beneficiary.events.BeneficiaryDeletedEvent;
import ma.enset.ebank.beneficiary.events.BeneficiaryUpdatedEvent;
import ma.enset.ebank.beneficiary.exceptions.InvalidBeneficiaryException;
import ma.enset.ebank.beneficiary.exceptions.InvalidRibException;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigInteger;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;
import static org.axonframework.modelling.command.AggregateLifecycle.markDeleted;

@Aggregate
@NoArgsConstructor // requis par Axon pour reconstruire l'agregat a partir des evenements
public class BeneficiaryAggregate {
    @AggregateIdentifier
    private String beneficiaryId;
    private String firstName;
    private String lastName;
    private String rib;
    private PersonType type;

    @CommandHandler
    public BeneficiaryAggregate(CreateBeneficiaryCommand command) {
        checkBusinessRules(command.firstName(), command.lastName(), command.rib(), command.type());
        apply(new BeneficiaryCreatedEvent(command.id(), command.firstName(), command.lastName(),
                command.rib(), command.type()));
    }

    @EventSourcingHandler
    public void on(BeneficiaryCreatedEvent event) {
        this.beneficiaryId = event.id();
        this.firstName = event.firstName();
        this.lastName = event.lastName();
        this.rib = event.rib();
        this.type = event.type();
    }

    @CommandHandler
    public void handle(UpdateBeneficiaryCommand command) {
        checkBusinessRules(command.firstName(), command.lastName(), command.rib(), command.type());
        apply(new BeneficiaryUpdatedEvent(command.id(), command.firstName(), command.lastName(),
                command.rib(), command.type()));
    }

    @EventSourcingHandler
    public void on(BeneficiaryUpdatedEvent event) {
        this.firstName = event.firstName();
        this.lastName = event.lastName();
        this.rib = event.rib();
        this.type = event.type();
    }

    @CommandHandler
    public void handle(DeleteBeneficiaryCommand command) {
        apply(new BeneficiaryDeletedEvent(command.id()));
    }

    @EventSourcingHandler
    public void on(BeneficiaryDeletedEvent event) {
        markDeleted();
    }

    private void checkBusinessRules(String firstName, String lastName, String rib, PersonType type) {
        if (type == null)
            throw new InvalidBeneficiaryException("Le type de personne est obligatoire");
        if (lastName == null || lastName.isBlank())
            throw new InvalidBeneficiaryException("Le nom du beneficiaire est obligatoire");
        // Une personne morale (societe) n'a pas de prenom
        if (type == PersonType.PHYSICAL && (firstName == null || firstName.isBlank()))
            throw new InvalidBeneficiaryException("Le prenom est obligatoire pour une personne physique");
        if (!isRibValid(rib))
            throw new InvalidRibException(rib);
    }

    /**
     * Simule l'appel au service REST de validation des RIB (POC).
     * RIB marocain : 24 chiffres (banque 3, ville 3, compte 16, cle 2).
     * La cle est choisie de sorte que le nombre complet soit divisible par 97.
     */
    private boolean isRibValid(String rib) {
        if (rib == null || !rib.matches("\\d{24}")) return false;
        return new BigInteger(rib).mod(BigInteger.valueOf(97)).intValue() == 0;
    }
}
