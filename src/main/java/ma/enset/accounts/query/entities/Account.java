package ma.enset.accounts.query.entities;

import jakarta.persistence.*;
import lombok.*;
import ma.enset.accounts.common.enums.AccountStatus;

import java.time.Instant;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Account {
    @Id
    private String id;              // même id que l'agrégat
    private double balance;
    private String currency;
    @Enumerated(EnumType.STRING)
    private AccountStatus status;
    private Instant createdAt;
}