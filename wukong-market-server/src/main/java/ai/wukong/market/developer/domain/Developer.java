package ai.wukong.market.developer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** A plugin developer/publisher. The {@code verified}/{@code official} flags drive trust badges. */
@Entity
@Table(name = "developer")
@Getter
@Setter
public class Developer {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false)
    private String name;

    private String email;

    @Column(nullable = false)
    private boolean verified = false;

    @Column(nullable = false)
    private boolean official = false;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
