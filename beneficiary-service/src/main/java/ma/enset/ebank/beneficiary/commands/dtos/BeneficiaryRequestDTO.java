package ma.enset.ebank.beneficiary.commands.dtos;

import ma.enset.ebank.beneficiary.enums.PersonType;

public record BeneficiaryRequestDTO(String firstName, String lastName, String rib, PersonType type) {
}
