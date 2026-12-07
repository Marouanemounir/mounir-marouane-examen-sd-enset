package ma.enset.ebank.beneficiary.query.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.enset.ebank.beneficiary.enums.PersonType;

@Entity
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Beneficiary {
    @Id
    private String id;
    private String firstName;
    private String lastName;
    private String rib;
    @Enumerated(EnumType.STRING)
    private PersonType type;
}
