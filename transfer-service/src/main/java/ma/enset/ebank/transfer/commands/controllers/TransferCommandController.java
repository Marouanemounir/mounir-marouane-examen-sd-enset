package ma.enset.ebank.transfer.commands.controllers;

import lombok.AllArgsConstructor;
import ma.enset.ebank.transfer.commands.commands.ChangeTransferStatusCommand;
import ma.enset.ebank.transfer.commands.commands.CreateTransferCommand;
import ma.enset.ebank.transfer.commands.dtos.StatusChangeRequestDTO;
import ma.enset.ebank.transfer.commands.dtos.TransferRequestDTO;
import ma.enset.ebank.transfer.enums.TransferStatus;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

@RestController
@RequestMapping("/commands/transfers")
@AllArgsConstructor
public class TransferCommandController {
    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    @PostMapping
    public CompletableFuture<String> create(@RequestBody TransferRequestDTO request) {
        return commandGateway.send(new CreateTransferCommand(
                UUID.randomUUID().toString(), request.beneficiaryId(), request.sourceRib(),
                request.amount(), request.description(), request.type()));
    }

    @PutMapping("/{id}/execute")
    public CompletableFuture<Void> execute(@PathVariable String id) {
        return commandGateway.send(new ChangeTransferStatusCommand(id, TransferStatus.EXECUTED, null));
    }

    @PutMapping("/{id}/reject")
    public CompletableFuture<Void> reject(@PathVariable String id, @RequestBody StatusChangeRequestDTO request) {
        return commandGateway.send(new ChangeTransferStatusCommand(id, TransferStatus.REJECTED, request.reason()));
    }

    @PutMapping("/{id}/cancel")
    public CompletableFuture<Void> cancel(@PathVariable String id,
                                          @RequestBody(required = false) StatusChangeRequestDTO request) {
        return commandGateway.send(new ChangeTransferStatusCommand(id, TransferStatus.CANCELED,
                request == null ? null : request.reason()));
    }

    @GetMapping("/{id}/events")
    public Stream<?> events(@PathVariable String id) {
        return eventStore.readEvents(id).asStream();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> exceptionHandler(Exception exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}
