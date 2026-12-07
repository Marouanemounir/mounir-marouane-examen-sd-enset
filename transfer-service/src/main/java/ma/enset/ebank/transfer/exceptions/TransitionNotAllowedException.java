package ma.enset.ebank.transfer.exceptions;

import ma.enset.ebank.transfer.enums.TransferStatus;

public class TransitionNotAllowedException extends RuntimeException {
    public TransitionNotAllowedException(TransferStatus from, TransferStatus to, String detail) {
        super(String.format("Transition %s -> %s interdite%s", from, to, detail == null ? "" : " : " + detail));
    }
}
