package ma.enset.ebank.beneficiary.query.repositories;

import ma.enset.ebank.beneficiary.query.entities.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, String> {
    List<Beneficiary> findByLastNameContainsIgnoreCaseOrFirstNameContainsIgnoreCase(String lastName, String firstName);
}
