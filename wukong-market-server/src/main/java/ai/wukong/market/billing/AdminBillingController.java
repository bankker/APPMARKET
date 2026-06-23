package ai.wukong.market.billing;

import ai.wukong.market.developer.domain.DeveloperRepository;
import ai.wukong.market.error.ApiException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/** Admin billing (M5) — record developer payouts and inspect revenue. Behind the admin token. */
@RestController
@RequestMapping("/api/admin/v1/developers")
public class AdminBillingController {

    private final BillingService billing;
    private final DeveloperRepository developers;

    public AdminBillingController(BillingService billing, DeveloperRepository developers) {
        this.billing = billing;
        this.developers = developers;
    }

    public record PayoutRequest(long amountCents, String currency, String note) {
    }

    public record PayoutResult(Long id, String developerId, long amountCents, String currency, Instant createdAt) {
    }

    @GetMapping("/{developerId}/revenue")
    public BillingService.DeveloperRevenue revenue(@PathVariable String developerId) {
        requireDeveloper(developerId);
        return billing.revenue(developerId);
    }

    @PostMapping("/{developerId}/payouts")
    public PayoutResult payout(@PathVariable String developerId, @RequestBody PayoutRequest req) {
        requireDeveloper(developerId);
        if (req.amountCents() <= 0) {
            throw ApiException.invalidRequest("amountCents must be positive");
        }
        // Don't pay out in a currency that doesn't match the developer's (single-currency) revenue.
        String revenueCurrency = billing.revenue(developerId).currency();
        if (revenueCurrency != null && !"MIXED".equals(revenueCurrency)
                && req.currency() != null && !revenueCurrency.equals(req.currency())) {
            throw ApiException.invalidRequest(
                    "payout currency " + req.currency() + " does not match revenue currency " + revenueCurrency);
        }
        var p = billing.recordPayout(developerId, req.amountCents(), req.currency(), req.note());
        return new PayoutResult(p.getId(), developerId, p.getAmountCents(), p.getCurrency(), p.getCreatedAt());
    }

    private void requireDeveloper(String developerId) {
        if (!developers.existsById(developerId)) {
            throw ApiException.notFound("developer not found: " + developerId);
        }
    }
}
