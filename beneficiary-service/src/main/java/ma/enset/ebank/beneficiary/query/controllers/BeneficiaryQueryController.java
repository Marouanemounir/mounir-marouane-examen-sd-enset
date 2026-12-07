package ma.enset.ebank.beneficiary.query.controllers;

import lombok.AllArgsConstructor;
import ma.enset.ebank.beneficiary.query.dtos.BeneficiaryListDTO;
import ma.enset.ebank.beneficiary.query.dtos.BeneficiaryResponseDTO;
import ma.enset.ebank.beneficiary.query.queries.GetAllBeneficiariesQuery;
import ma.enset.ebank.beneficiary.query.queries.GetBeneficiaryByIdQuery;
import ma.enset.ebank.beneficiary.query.queries.SearchBeneficiariesQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/query/beneficiaries")
@AllArgsConstructor
public class BeneficiaryQueryController {
    private final QueryGateway queryGateway;

    @GetMapping
    public CompletableFuture<List<BeneficiaryResponseDTO>> all() {
        return queryGateway.query(new GetAllBeneficiariesQuery(),
                ResponseTypes.instanceOf(BeneficiaryListDTO.class)).thenApply(BeneficiaryListDTO::items);
    }

    @GetMapping("/{id}")
    public CompletableFuture<BeneficiaryResponseDTO> byId(@PathVariable String id) {
        return queryGateway.query(new GetBeneficiaryByIdQuery(id),
                ResponseTypes.instanceOf(BeneficiaryResponseDTO.class));
    }

    @GetMapping("/search")
    public CompletableFuture<List<BeneficiaryResponseDTO>> search(@RequestParam(defaultValue = "") String keyword) {
        return queryGateway.query(new SearchBeneficiariesQuery(keyword),
                ResponseTypes.instanceOf(BeneficiaryListDTO.class)).thenApply(BeneficiaryListDTO::items);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> exceptionHandler(Exception exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}
