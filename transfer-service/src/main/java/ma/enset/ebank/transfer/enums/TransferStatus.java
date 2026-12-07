package ma.enset.ebank.transfer.enums;

import java.util.Set;

/**
 * Cycle de vie d'un virement : seul PENDING peut evoluer, vers EXECUTED, REJECTED ou CANCELED.
 * Les trois autres etats sont terminaux.
 */
public enum TransferStatus {
    PENDING, EXECUTED, REJECTED, CANCELED;

    public Set<TransferStatus> allowedTransitions() {
        return switch (this) {
            case PENDING -> Set.of(EXECUTED, REJECTED, CANCELED);
            case EXECUTED, REJECTED, CANCELED -> Set.of();
        };
    }

    public boolean canTransitionTo(TransferStatus target) {
        return allowedTransitions().contains(target);
    }
}
