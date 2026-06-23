package ai.wukong.market.instance.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** A registered CRM instance/tenant that consumes the marketplace (data plane). */
@Entity
@Table(name = "instance")
@Getter
@Setter
public class Instance {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(name = "base_url", length = 1024)
    private String baseUrl;

    @Column(nullable = false, length = 32)
    private String status = "active";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
