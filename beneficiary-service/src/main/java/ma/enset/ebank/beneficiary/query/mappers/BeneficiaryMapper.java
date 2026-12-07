package ma.enset.ebank.beneficiary.query.mappers;

import ma.enset.ebank.beneficiary.query.dtos.BeneficiaryResponseDTO;
import ma.enset.ebank.beneficiary.query.entities.Beneficiary;
import org.springframework.stereotype.Component;

@Component
public class BeneficiaryMapper {
    public BeneficiaryResponseDTO toDto(Beneficiary b) {
        return new BeneficiaryResponseDTO(b.getId(), b.getFirstName(), b.getLastName(), b.getRib(), b.getType());
    }
}
