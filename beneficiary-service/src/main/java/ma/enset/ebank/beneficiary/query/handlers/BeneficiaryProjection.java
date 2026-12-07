package ma.enset.ebank.beneficiary.query.handlers;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.ebank.beneficiary.events.BeneficiaryCreatedEvent;
import ma.enset.ebank.beneficiary.events.BeneficiaryDeletedEvent;
import ma.enset.ebank.beneficiary.events.BeneficiaryUpdatedEvent;
import ma.enset.ebank.beneficiary.exceptions.BeneficiaryNotFoundException;
import ma.enset.ebank.beneficiary.query.dtos.BeneficiaryListDTO;
import ma.enset.ebank.beneficiary.query.dtos.BeneficiaryResponseDTO;
import ma.enset.ebank.beneficiary.query.entities.Beneficiary;
import ma.enset.ebank.beneficiary.query.mappers.BeneficiaryMapper;
import ma.enset.ebank.beneficiary.query.queries.GetAllBeneficiariesQuery;
import ma.enset.ebank.beneficiary.query.queries.GetBeneficiaryByIdQuery;
import ma.enset.ebank.beneficiary.query.queries.SearchBeneficiariesQuery;
import ma.enset.ebank.beneficiary.query.repositories.BeneficiaryRepository;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@AllArgsConstructor
@Slf4j
@Transactional
public class BeneficiaryProjection {
    private final BeneficiaryRepository beneficiaryRepository;
    private final BeneficiaryMapper mapper;

    @EventHandler
    public void on(BeneficiaryCreatedEvent event) {
        log.info("Projection <- BeneficiaryCreatedEvent {}", event.id());
        beneficiaryRepository.save(Beneficiary.builder()
                .id(event.id())
                .firstName(event.firstName())
                .lastName(event.lastName())
                .rib(event.rib())
                .type(event.type())
                .build());
    }

    @EventHandler
    public void on(BeneficiaryUpdatedEvent event) {
        log.info("Projection <- BeneficiaryUpdatedEvent {}", event.id());
        Beneficiary beneficiary = beneficiaryRepository.findById(event.id())
                .orElseThrow(() -> new BeneficiaryNotFoundException(event.id()));
        beneficiary.setFirstName(event.firstName());
        beneficiary.setLastName(event.lastName());
        beneficiary.setRib(event.rib());
        beneficiary.setType(event.type());
    }

    @EventHandler
    public void on(BeneficiaryDeletedEvent event) {
        log.info("Projection <- BeneficiaryDeletedEvent {}", event.id());
        beneficiaryRepository.deleteById(event.id());
    }

    @QueryHandler
    public BeneficiaryListDTO on(GetAllBeneficiariesQuery query) {
        return new BeneficiaryListDTO(beneficiaryRepository.findAll().stream().map(mapper::toDto).toList());
    }

    @QueryHandler
    public BeneficiaryResponseDTO on(GetBeneficiaryByIdQuery query) {
        return beneficiaryRepository.findById(query.id()).map(mapper::toDto)
                .orElseThrow(() -> new BeneficiaryNotFoundException(query.id()));
    }

    @QueryHandler
    public BeneficiaryListDTO on(SearchBeneficiariesQuery query) {
        return new BeneficiaryListDTO(beneficiaryRepository
                .findByLastNameContainsIgnoreCaseOrFirstNameContainsIgnoreCase(query.keyword(), query.keyword())
                .stream().map(mapper::toDto).toList());
    }
}
