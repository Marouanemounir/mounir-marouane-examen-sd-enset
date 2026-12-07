package ma.enset.ebank.beneficiary.commands.commands;

import ma.enset.ebank.beneficiary.enums.PersonType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record UpdateBeneficiaryCommand(
        @TargetAggregateIdentifier String id,
        String firstName,
        String lastName,
        String rib,
        PersonType type) {
}
