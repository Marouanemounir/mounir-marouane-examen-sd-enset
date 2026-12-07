package ma.enset.ebank.beneficiary.exceptions;

public class BeneficiaryNotFoundException extends RuntimeException {
    public BeneficiaryNotFoundException(String id) {
        super(String.format("Beneficiaire %s introuvable", id));
    }
}
