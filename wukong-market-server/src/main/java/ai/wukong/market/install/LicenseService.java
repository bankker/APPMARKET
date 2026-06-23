package ai.wukong.market.install;

import ai.wukong.market.common.ApiKeys;
import ai.wukong.market.install.domain.PluginLicense;
import ai.wukong.market.install.domain.PluginLicenseRepository;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.plugin.contract.ContractConstants;
import ai.wukong.plugin.contract.dto.LicenseHeartbeatResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.time.Instant;

/**
 * Licensing (§6). Free plugins get a null key and are always active; paid plugins get a license key
 * per (instance, plugin). Heartbeat returns the current status + offline grace.
 */
@Service
public class LicenseService {

    private static final long DEFAULT_GRACE_SECONDS = 604800; // 7 days

    private final PluginLicenseRepository licenses;

    public LicenseService(PluginLicenseRepository licenses) {
        this.licenses = licenses;
    }

    /** Ensure a license row exists for the install; returns the license key (null for free). */
    @Transactional
    public String ensureLicense(String instanceId, Plugin plugin) {
        PluginLicense license = licenses.findByInstanceIdAndPluginId(instanceId, plugin.getPluginId())
                .orElseGet(PluginLicense::new);
        boolean free = ContractConstants.PRICING_FREE.equals(plugin.getPricingModel())
                || plugin.getPricingModel() == null;

        if (license.getId() == null) {
            license.setInstanceId(instanceId);
            license.setPluginId(plugin.getPluginId());
            license.setStatus(ContractConstants.LICENSE_ACTIVE);
            license.setGraceSeconds(DEFAULT_GRACE_SECONDS);
            license.setLicenseKey(free ? null : "lic_" + ApiKeys.generate("k").hash().substring(0, 32));
            licenses.save(license);
        }
        return license.getLicenseKey();
    }

    /**
     * §2.6 heartbeat. {@code instanceId} is the AUTHENTICATED instance (never the request body), so an
     * instance can only check its own licenses. {@code status} and {@code valid} always agree:
     * key mismatch ⇒ revoked; past {@code expiresAt} or stored {@code expired} ⇒ expired; stored
     * {@code revoked} ⇒ revoked; otherwise active.
     */
    @Transactional
    public LicenseHeartbeatResponse heartbeat(String instanceId, String pluginId, String licenseKey) {
        String checkedAt = DateTimeFormatter.ISO_INSTANT.format(Instant.now());
        if (pluginId == null || pluginId.isBlank()) {
            return resp(false, ContractConstants.LICENSE_EXPIRED, DEFAULT_GRACE_SECONDS, checkedAt);
        }
        PluginLicense license = licenses.findByInstanceIdAndPluginId(instanceId, pluginId).orElse(null);

        // No license row: a free plugin presents no key ⇒ active; a non-empty key for an unknown
        // license is not valid.
        if (license == null) {
            boolean free = licenseKey == null || licenseKey.isBlank();
            return resp(free, free ? ContractConstants.LICENSE_ACTIVE : ContractConstants.LICENSE_EXPIRED,
                    DEFAULT_GRACE_SECONDS, checkedAt);
        }

        boolean keyMatches = (license.getLicenseKey() == null && (licenseKey == null || licenseKey.isBlank()))
                || (license.getLicenseKey() != null && license.getLicenseKey().equals(licenseKey));
        boolean timeExpired = license.getExpiresAt() != null && !license.getExpiresAt().isAfter(Instant.now());

        String status;
        if (!keyMatches || ContractConstants.LICENSE_REVOKED.equals(license.getStatus())) {
            status = ContractConstants.LICENSE_REVOKED;
        } else if (timeExpired || ContractConstants.LICENSE_EXPIRED.equals(license.getStatus())) {
            status = ContractConstants.LICENSE_EXPIRED;
        } else {
            status = ContractConstants.LICENSE_ACTIVE;
        }
        return resp(ContractConstants.LICENSE_ACTIVE.equals(status), status, license.getGraceSeconds(), checkedAt);
    }

    /** Operator action (M5/M6): revoke or expire a license so a subsequent heartbeat disables it (§6). */
    @Transactional
    public boolean setStatus(String instanceId, String pluginId, String status) {
        return licenses.findByInstanceIdAndPluginId(instanceId, pluginId).map(l -> {
            l.setStatus(status);
            if (ContractConstants.LICENSE_EXPIRED.equals(status) && l.getExpiresAt() == null) {
                l.setExpiresAt(Instant.now());
            } else if (ContractConstants.LICENSE_ACTIVE.equals(status)) {
                l.setExpiresAt(null);   // re-activation must clear any past time bound, else heartbeat re-expires it
            }
            licenses.save(l);
            return true;
        }).orElse(false);
    }

    private static LicenseHeartbeatResponse resp(boolean valid, String status, long grace, String checkedAt) {
        return LicenseHeartbeatResponse.builder()
                .valid(valid).status(status).graceSeconds(grace).checkedAt(checkedAt).build();
    }
}
