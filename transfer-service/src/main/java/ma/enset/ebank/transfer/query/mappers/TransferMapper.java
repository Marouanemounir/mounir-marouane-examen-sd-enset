package ma.enset.ebank.transfer.query.mappers;

import ma.enset.ebank.transfer.query.dtos.TransferResponseDTO;
import ma.enset.ebank.transfer.query.entities.Transfer;
import org.springframework.stereotype.Component;

@Component
public class TransferMapper {
    public TransferResponseDTO toDto(Transfer t) {
        return new TransferResponseDTO(t.getId(), t.getBeneficiaryId(), t.getSourceRib(), t.getAmount(),
                t.getDescription(), t.getDate(), t.getType(), t.getStatus(), t.getStatusReason());
    }
}
