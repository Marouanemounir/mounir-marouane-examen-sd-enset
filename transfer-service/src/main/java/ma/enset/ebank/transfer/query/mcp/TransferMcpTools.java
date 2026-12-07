package ma.enset.ebank.transfer.query.mcp;

import lombok.AllArgsConstructor;
import ma.enset.ebank.transfer.enums.TransferStatus;
import ma.enset.ebank.transfer.query.dtos.TransferListDTO;
import ma.enset.ebank.transfer.query.dtos.TransferResponseDTO;
import ma.enset.ebank.transfer.query.queries.GetAllTransfersQuery;
import ma.enset.ebank.transfer.query.queries.GetTransferByIdQuery;
import ma.enset.ebank.transfer.query.queries.GetTransfersByBeneficiaryQuery;
import ma.enset.ebank.transfer.query.queries.GetTransfersByStatusQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/** Outils MCP en lecture seule sur les virements. */
@Component
@AllArgsConstructor
public class TransferMcpTools {
    private final QueryGateway queryGateway;

    @Tool(name = "listTransfers",
          description = "Liste les virements, du plus recent au plus ancien (montant en DH, type NORMAL ou INSTANT, etat)")
    public List<TransferResponseDTO> listTransfers() {
        return queryGateway.query(new GetAllTransfersQuery(),
                ResponseTypes.instanceOf(TransferListDTO.class)).join().items();
    }

    @Tool(name = "listTransfersByStatus", description = "Liste les virements dans un etat donne")
    public List<TransferResponseDTO> listTransfersByStatus(
            @ToolParam(description = "Etat : PENDING, EXECUTED, REJECTED ou CANCELED") TransferStatus status) {
        return queryGateway.query(new GetTransfersByStatusQuery(status),
                ResponseTypes.instanceOf(TransferListDTO.class)).join().items();
    }

    @Tool(name = "listTransfersByBeneficiary", description = "Liste les virements envoyes a un beneficiaire")
    public List<TransferResponseDTO> listTransfersByBeneficiary(
            @ToolParam(description = "Identifiant (UUID) du beneficiaire") String beneficiaryId) {
        return queryGateway.query(new GetTransfersByBeneficiaryQuery(beneficiaryId),
                ResponseTypes.instanceOf(TransferListDTO.class)).join().items();
    }

    @Tool(name = "getTransferById", description = "Retourne le detail d'un virement, y compris le motif de rejet ou d'annulation")
    public TransferResponseDTO getTransferById(@ToolParam(description = "Identifiant (UUID) du virement") String id) {
        return queryGateway.query(new GetTransferByIdQuery(id),
                ResponseTypes.instanceOf(TransferResponseDTO.class)).join();
    }
}
