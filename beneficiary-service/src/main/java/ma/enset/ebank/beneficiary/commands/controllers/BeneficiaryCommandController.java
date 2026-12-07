package ma.enset.ebank.beneficiary.commands.controllers;

import lombok.AllArgsConstructor;
import ma.enset.ebank.beneficiary.commands.commands.CreateBeneficiaryCommand;
import ma.enset.ebank.beneficiary.commands.commands.DeleteBeneficiaryCommand;
import ma.enset.ebank.beneficiary.commands.commands.UpdateBeneficiaryCommand;
import ma.enset.ebank.beneficiary.commands.dtos.BeneficiaryRequestDTO;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

@RestController
@RequestMapping("/commands/beneficiaries")
@AllArgsConstructor
public class BeneficiaryCommandController {
    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    @PostMapping
    public CompletableFuture<String> create(@RequestBody BeneficiaryRequestDTO request) {
        return commandGateway.send(new CreateBeneficiaryCommand(
                UUID.randomUUID().toString(),
                request.firstName(), request.lastName(), request.rib(), request.type()));
    }

    @PutMapping("/{id}")
    public CompletableFuture<Void> update(@PathVariable String id, @RequestBody BeneficiaryRequestDTO request) {
        return commandGateway.send(new UpdateBeneficiaryCommand(
                id, request.firstName(), request.lastName(), request.rib(), request.type()));
    }

    @DeleteMapping("/{id}")
    public CompletableFuture<Void> delete(@PathVariable String id) {
        return commandGateway.send(new DeleteBeneficiaryCommand(id));
    }

    // Historique des evenements de l'agregat, lu directement dans l'Event Store
    @GetMapping("/{id}/events")
    public Stream<?> events(@PathVariable String id) {
        return eventStore.readEvents(id).asStream();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> exceptionHandler(Exception exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}
