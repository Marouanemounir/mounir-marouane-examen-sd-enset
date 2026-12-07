package ma.enset.ebank.beneficiary.exceptions;

public class InvalidRibException extends RuntimeException {
    public InvalidRibException(String rib) {
        super(String.format("RIB invalide : %s", rib));
    }
}
