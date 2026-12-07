package ma.enset.ebank.transfer.exceptions;

public class TransferNotFoundException extends RuntimeException {
    public TransferNotFoundException(Object value) {
        super(String.format("Virement %s introuvable", value));
    }
}
