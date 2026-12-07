package ma.enset.ebank.beneficiary.events;

import ma.enset.ebank.beneficiary.enums.PersonType;

public record BeneficiaryUpdatedEvent(String id, String firstName, String lastName, String rib, PersonType type) {
}
