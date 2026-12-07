package ma.enset.ebank.transfer.exceptions;

public class BalanceNotSufficientException extends RuntimeException {
    public BalanceNotSufficientException(Object value) {
        super(String.format("Solde insuffisant sur le compte %s", value));
    }
}
