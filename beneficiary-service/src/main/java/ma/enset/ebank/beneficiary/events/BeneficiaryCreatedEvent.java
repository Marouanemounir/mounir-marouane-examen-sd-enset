package ma.enset.ebank.beneficiary.events;

import ma.enset.ebank.beneficiary.enums.PersonType;

public record BeneficiaryCreatedEvent(String id, String firstName, String lastName, String rib, PersonType type) {
}
