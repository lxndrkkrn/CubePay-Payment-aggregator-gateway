package org.example.bank.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import jakarta.persistence.Id;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bank_transactions")
@ToString
@Getter
@Setter

public class BankTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String uuid;

    @NotNull
    private LocalDateTime createdAt = LocalDateTime.now();

    @NotNull
    private String status = "PROCESSING";

    @NotNull
    private BigDecimal amount;

    @NotNull
    private String currency;

    @NotNull
    private String callbackUrl;

    private String description;

    @PrePersist
    private void init() {
        if (this.uuid == null) {
            this.uuid = UUID.randomUUID().toString();
        }
    }
}
