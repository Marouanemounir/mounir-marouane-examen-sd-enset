package ma.enset.ebank.transfer.query.repositories;

import ma.enset.ebank.transfer.enums.TransferStatus;
import ma.enset.ebank.transfer.query.entities.Transfer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransferRepository extends JpaRepository<Transfer, String> {
    List<Transfer> findByBeneficiaryIdOrderByDateDesc(String beneficiaryId);
    List<Transfer> findByStatusOrderByDateDesc(TransferStatus status);
    List<Transfer> findAllByOrderByDateDesc();
}
