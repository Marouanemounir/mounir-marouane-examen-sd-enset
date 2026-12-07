package ma.enset.ebank.transfer.events;

import ma.enset.ebank.transfer.enums.TransferStatus;

import java.time.Instant;

public record TransferStatusChangedEvent(
        String id,
        TransferStatus previousStatus,
        TransferStatus newStatus,
        String reason,
        Instant date) {
}
