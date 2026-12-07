package ma.enset.ebank.beneficiary.query.mcp;

import lombok.AllArgsConstructor;
import ma.enset.ebank.beneficiary.query.dtos.BeneficiaryListDTO;
import ma.enset.ebank.beneficiary.query.dtos.BeneficiaryResponseDTO;
import ma.enset.ebank.beneficiary.query.queries.GetAllBeneficiariesQuery;
import ma.enset.ebank.beneficiary.query.queries.GetBeneficiaryByIdQuery;
import ma.enset.ebank.beneficiary.query.queries.SearchBeneficiariesQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outils MCP exposes au chatbot. Ils passent uniquement par le QueryGateway :
 * l'assistant peut consulter les beneficiaires mais ne peut pas les modifier.
 */
@Component
@AllArgsConstructor
public class BeneficiaryMcpTools {
    private final QueryGateway queryGateway;

    @Tool(name = "listBeneficiaries",
          description = "Liste tous les beneficiaires enregistres (id, prenom, nom, RIB, type PHYSICAL ou MORAL)")
    public List<BeneficiaryResponseDTO> listBeneficiaries() {
        return queryGateway.query(new GetAllBeneficiariesQuery(),
                ResponseTypes.instanceOf(BeneficiaryListDTO.class)).join().items();
    }

    @Tool(name = "getBeneficiaryById", description = "Retourne le detail d'un beneficiaire a partir de son identifiant")
    public BeneficiaryResponseDTO getBeneficiaryById(@ToolParam(description = "Identifiant (UUID) du beneficiaire") String id) {
        return queryGateway.query(new GetBeneficiaryByIdQuery(id),
                ResponseTypes.instanceOf(BeneficiaryResponseDTO.class)).join();
    }

    @Tool(name = "searchBeneficiaries", description = "Recherche des beneficiaires dont le nom ou le prenom contient un mot-cle")
    public List<BeneficiaryResponseDTO> searchBeneficiaries(@ToolParam(description = "Mot-cle recherche dans le nom ou le prenom") String keyword) {
        return queryGateway.query(new SearchBeneficiariesQuery(keyword),
                ResponseTypes.instanceOf(BeneficiaryListDTO.class)).join().items();
    }
}
