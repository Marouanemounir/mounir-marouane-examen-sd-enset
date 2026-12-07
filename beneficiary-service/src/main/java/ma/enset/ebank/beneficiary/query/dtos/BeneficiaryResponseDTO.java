package ma.enset.ebank.beneficiary.query.dtos;

import ma.enset.ebank.beneficiary.enums.PersonType;

public record BeneficiaryResponseDTO(String id, String firstName, String lastName, String rib, PersonType type) {
}
