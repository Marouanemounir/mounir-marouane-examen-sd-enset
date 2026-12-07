package ma.enset.ebank.transfer.query.handlers;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.ebank.transfer.events.TransferCreatedEvent;
import ma.enset.ebank.transfer.events.TransferStatusChangedEvent;
import ma.enset.ebank.transfer.exceptions.TransferNotFoundException;
import ma.enset.ebank.transfer.query.dtos.TransferListDTO;
import ma.enset.ebank.transfer.query.dtos.TransferResponseDTO;
import ma.enset.ebank.transfer.query.entities.Transfer;
import ma.enset.ebank.transfer.query.mappers.TransferMapper;
import ma.enset.ebank.transfer.query.queries.GetAllTransfersQuery;
import ma.enset.ebank.transfer.query.queries.GetTransferByIdQuery;
import ma.enset.ebank.transfer.query.queries.GetTransfersByBeneficiaryQuery;
import ma.enset.ebank.transfer.query.queries.GetTransfersByStatusQuery;
import ma.enset.ebank.transfer.query.repositories.TransferRepository;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@AllArgsConstructor
@Slf4j
@Transactional
public class TransferProjection {
    private final TransferRepository transferRepository;
    private final TransferMapper mapper;

    @EventHandler
    public void on(TransferCreatedEvent event) {
        log.info("Projection <- TransferCreatedEvent {}", event.id());
        transferRepository.save(Transfer.builder()
                .id(event.id())
                .beneficiaryId(event.beneficiaryId())
                .sourceRib(event.sourceRib())
                .amount(event.amount())
                .description(event.description())
                .date(event.date())
                .type(event.type())
                .status(event.status())
                .lastUpdate(event.date())
                .build());
    }

    @EventHandler
    public void on(TransferStatusChangedEvent event) {
        log.info("Projection <- TransferStatusChangedEvent {} {} -> {}", event.id(), event.previousStatus(), event.newStatus());
        Transfer transfer = transferRepository.findById(event.id())
                .orElseThrow(() -> new TransferNotFoundException(event.id()));
        transfer.setStatus(event.newStatus());
        transfer.setStatusReason(event.reason());
        transfer.setLastUpdate(event.date());
    }

    @QueryHandler
    public TransferListDTO on(GetAllTransfersQuery query) {
        return toList(transferRepository.findAllByOrderByDateDesc());
    }

    @QueryHandler
    public TransferResponseDTO on(GetTransferByIdQuery query) {
        return transferRepository.findById(query.id()).map(mapper::toDto)
                .orElseThrow(() -> new TransferNotFoundException(query.id()));
    }

    @QueryHandler
    public TransferListDTO on(GetTransfersByBeneficiaryQuery query) {
        return toList(transferRepository.findByBeneficiaryIdOrderByDateDesc(query.beneficiaryId()));
    }

    @QueryHandler
    public TransferListDTO on(GetTransfersByStatusQuery query) {
        return toList(transferRepository.findByStatusOrderByDateDesc(query.status()));
    }

    private TransferListDTO toList(List<Transfer> transfers) {
        return new TransferListDTO(transfers.stream().map(mapper::toDto).toList());
    }
}
