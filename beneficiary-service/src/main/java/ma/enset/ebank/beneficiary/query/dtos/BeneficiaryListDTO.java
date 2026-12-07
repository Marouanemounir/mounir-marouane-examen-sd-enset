package ma.enset.ebank.beneficiary.query.dtos;

import java.util.List;

/**
 * Enveloppe des resultats de liste. Avec le serialiseur Jackson d'Axon, une List generique
 * renvoyee par un @QueryHandler perd le type de ses elements en traversant Axon Server ;
 * declarer la liste dans un record conserve ce type.
 */
public record BeneficiaryListDTO(List<BeneficiaryResponseDTO> items) {
}
