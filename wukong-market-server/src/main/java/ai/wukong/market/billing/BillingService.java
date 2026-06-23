package ai.wukong.market.billing;

import ai.wukong.market.billing.domain.DeveloperPayout;
import ai.wukong.market.billing.domain.DeveloperPayoutRepository;
import ai.wukong.market.billing.domain.PluginPurchase;
import ai.wukong.market.billing.domain.PluginPurchaseRepository;
import ai.wukong.market.registry.domain.Plugin;
import ai.wukong.market.registry.domain.PluginRepository;
import ai.wukong.plugin.contract.ContractConstants;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Billing (M5): record paid installs as purchases, compute developer revenue share, manage payouts. */
@Service
public class BillingService {

    private final PluginPurchaseRepository purchases;
    private final DeveloperPayoutRepository payouts;
    private final PluginRepository plugins;
    private final WukongBillingProperties props;

    public BillingService(PluginPurchaseRepository purchases, DeveloperPayoutRepository payouts,
                          PluginRepository plugins, WukongBillingProperties props) {
        this.purchases = purchases;
        this.payouts = payouts;
        this.plugins = plugins;
        this.props = props;
    }

    public record DeveloperRevenue(long installs, long grossCents, long netCents,
                                   long paidOutCents, long balanceCents, double share, String currency) {
    }

    /** Record a purchase if the plugin is paid; no-op for free plugins. */
    @Transactional
    public void recordPurchaseIfPaid(String instanceId, Plugin plugin) {
        boolean paid = !ContractConstants.PRICING_FREE.equals(plugin.getPricingModel())
                && plugin.getPricingModel() != null
                && plugin.getPricingAmountCents() != null
                && plugin.getPricingAmountCents() > 0;
        if (!paid) {
            return;
        }
        PluginPurchase p = new PluginPurchase();
        p.setInstanceId(instanceId);
        p.setPluginId(plugin.getPluginId());
        p.setDeveloperId(plugin.getDeveloperId());
        p.setAmountCents(plugin.getPricingAmountCents());
        p.setCurrency(plugin.getPricingCurrency());
        p.setModel(plugin.getPricingModel());
        purchases.save(p);
    }

    @Transactional
    public DeveloperPayout recordPayout(String developerId, long amountCents, String currency, String note) {
        DeveloperPayout payout = new DeveloperPayout();
        payout.setDeveloperId(developerId);
        payout.setAmountCents(amountCents);
        payout.setCurrency(currency);
        payout.setNote(note);
        return payouts.save(payout);
    }

    @Transactional(readOnly = true)
    public List<DeveloperPayout> payouts(String developerId) {
        return payouts.findByDeveloperId(developerId);
    }

    @Transactional(readOnly = true)
    public DeveloperRevenue revenue(String developerId) {
        long installs = plugins.findAll().stream()
                .filter(p -> developerId.equals(p.getDeveloperId()))
                .mapToLong(Plugin::getInstallCount).sum();
        List<PluginPurchase> devPurchases = purchases.findByDeveloperId(developerId);
        long gross = devPurchases.stream().mapToLong(PluginPurchase::getAmountCents).sum();
        long net = Math.round(gross * props.getDeveloperShare());
        long paidOut = payouts.findByDeveloperId(developerId).stream()
                .mapToLong(DeveloperPayout::getAmountCents).sum();
        return new DeveloperRevenue(installs, gross, net, paidOut, net - paidOut,
                props.getDeveloperShare(), dominantCurrency(devPurchases));
    }

    /** The developer's single revenue currency, or "MIXED" if purchases span currencies (then totals are indicative). */
    private static String dominantCurrency(List<PluginPurchase> purchases) {
        List<String> distinct = purchases.stream()
                .map(PluginPurchase::getCurrency).filter(c -> c != null).distinct().toList();
        if (distinct.isEmpty()) {
            return null;
        }
        return distinct.size() == 1 ? distinct.get(0) : "MIXED";
    }
}
