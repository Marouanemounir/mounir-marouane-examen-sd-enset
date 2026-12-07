package ma.enset.ebank.transfer.query.dtos;

import java.util.List;

/** Enveloppe de liste : conserve le type des elements a travers Axon Server (serialiseur Jackson). */
public record TransferListDTO(List<TransferResponseDTO> items) {
}
