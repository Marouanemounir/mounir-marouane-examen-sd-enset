package ma.enset.ebank.transfer.query.queries;

import ma.enset.ebank.transfer.enums.TransferStatus;

public record GetTransfersByStatusQuery(TransferStatus status) {
}
