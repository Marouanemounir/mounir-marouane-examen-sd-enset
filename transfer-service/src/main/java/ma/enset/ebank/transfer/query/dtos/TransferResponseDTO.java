package ma.enset.ebank.transfer.query.dtos;

import ma.enset.ebank.transfer.enums.TransferStatus;
import ma.enset.ebank.transfer.enums.TransferType;

import java.math.BigDecimal;
import java.time.Instant;

public record TransferResponseDTO(String id, String beneficiaryId, String sourceRib, BigDecimal amount,
                                  String description, Instant date, TransferType type,
                                  TransferStatus status, String statusReason) {
}
