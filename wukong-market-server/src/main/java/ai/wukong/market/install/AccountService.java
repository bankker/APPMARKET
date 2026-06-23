package ai.wukong.market.install;

import ai.wukong.market.billing.domain.PluginPurchase;
import ai.wukong.market.billing.domain.PluginPurchaseRepository;
import ai.wukong.market.install.domain.PluginLicense;
import ai.wukong.market.install.domain.PluginLicenseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Read model for the consumer "Account & Billing" page (licenses + purchase history for an instance). */
@Service
public class AccountService {

    private final PluginLicenseRepository licenses;
    private final PluginPurchaseRepository purchases;

    public AccountService(PluginLicenseRepository licenses, PluginPurchaseRepository purchases) {
        this.licenses = licenses;
        this.purchases = purchases;
    }

    public record LicenseView(String pluginId, String status, boolean hasKey, long graceSeconds) {
    }

    public record PurchaseView(String pluginId, long amountCents, String currency, String model, Instant createdAt) {
    }

    public record AccountBilling(List<LicenseView> licenses, List<PurchaseView> purchases) {
    }

    @Transactional(readOnly = true)
    public AccountBilling billing(String instanceId) {
        List<LicenseView> lic = licenses.findByInstanceId(instanceId).stream()
                .map(l -> new LicenseView(l.getPluginId(), l.getStatus(), l.getLicenseKey() != null, l.getGraceSeconds()))
                .toList();
        List<PurchaseView> pur = purchases.findByInstanceId(instanceId).stream()
                .map(p -> new PurchaseView(p.getPluginId(), p.getAmountCents(), p.getCurrency(), p.getModel(), p.getCreatedAt()))
                .toList();
        return new AccountBilling(lic, pur);
    }
}
