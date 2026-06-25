package ai.wukong.market.developer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** Login credentials for a developer (email + password hash). Maps 1:1 to {@link Developer}. */
@Entity
@Table(name = "developer_account")
@Getter
@Setter
public class DeveloperAccount {

    @Id
    @Column(name = "developer_id", length = 64)
    private String developerId;

    @Column(nullable = false, length = 320, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
