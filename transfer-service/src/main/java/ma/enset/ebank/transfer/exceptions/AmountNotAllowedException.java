package ma.enset.ebank.transfer.exceptions;

public class AmountNotAllowedException extends RuntimeException {
    public AmountNotAllowedException(Object value) {
        super(String.format("Le montant doit etre strictement superieur a 100 DH (montant recu : %s)", value));
    }
}
