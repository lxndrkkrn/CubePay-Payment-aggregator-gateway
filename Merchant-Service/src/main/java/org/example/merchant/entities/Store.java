package org.example.merchant.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.UUID;

@Entity
@Table(name = "stores", indexes = {
        @Index(name = "idx_store_uuid", columnList = "uuid", unique = true),
        @Index(name = "idx_store_public_key", columnList = "publicApiKey", unique = true)
})
@ToString(exclude = "secretApiKey")
@Getter
@Setter

public class Store {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String uuid;

    @NotNull
    private String status = "PENDING_BALANCE"; // or ACTIVE, DISABLE, BANNED, ERROR, STOP and more...

    @Column(unique = true)
    private Long balanceId;

    @NotNull
    private Integer transactionsPerMinuteLimit = 60;

    @NotNull @NotBlank
    private String secretApiKey;

    @NotNull @NotBlank
    private String publicApiKey;

    @NotNull
    private String name;

    @PrePersist
    private void init() {
        if (this.uuid == null) {
            this.uuid = UUID.randomUUID().toString();
        }
    }
}

