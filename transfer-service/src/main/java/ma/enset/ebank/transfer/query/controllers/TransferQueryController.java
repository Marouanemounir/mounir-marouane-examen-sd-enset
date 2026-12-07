package ma.enset.ebank.transfer.query.controllers;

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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/query/transfers")
@AllArgsConstructor
public class TransferQueryController {
    private final QueryGateway queryGateway;

    @GetMapping
    public CompletableFuture<List<TransferResponseDTO>> all(@RequestParam(required = false) TransferStatus status) {
        Object query = status == null ? new GetAllTransfersQuery() : new GetTransfersByStatusQuery(status);
        return queryGateway.query(query, ResponseTypes.instanceOf(TransferListDTO.class))
                .thenApply(TransferListDTO::items);
    }

    @GetMapping("/{id}")
    public CompletableFuture<TransferResponseDTO> byId(@PathVariable String id) {
        return queryGateway.query(new GetTransferByIdQuery(id), ResponseTypes.instanceOf(TransferResponseDTO.class));
    }

    @GetMapping("/beneficiary/{beneficiaryId}")
    public CompletableFuture<List<TransferResponseDTO>> byBeneficiary(@PathVariable String beneficiaryId) {
        return queryGateway.query(new GetTransfersByBeneficiaryQuery(beneficiaryId),
                ResponseTypes.instanceOf(TransferListDTO.class)).thenApply(TransferListDTO::items);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> exceptionHandler(Exception exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}
