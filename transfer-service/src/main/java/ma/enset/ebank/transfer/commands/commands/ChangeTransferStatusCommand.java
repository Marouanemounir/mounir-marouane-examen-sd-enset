package ma.enset.ebank.transfer.commands.commands;

import ma.enset.ebank.transfer.enums.TransferStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record ChangeTransferStatusCommand(
        @TargetAggregateIdentifier String id,
        TransferStatus targetStatus,
        String reason) {
}
