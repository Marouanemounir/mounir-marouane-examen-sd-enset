package ma.enset.ebank.transfer.commands.dtos;

import ma.enset.ebank.transfer.enums.TransferType;

import java.math.BigDecimal;

public record TransferRequestDTO(String beneficiaryId, String sourceRib, BigDecimal amount,
                                 String description, TransferType type) {
}
