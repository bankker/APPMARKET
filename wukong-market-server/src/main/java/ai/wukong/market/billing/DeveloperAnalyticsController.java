package ai.wukong.market.billing;

import ai.wukong.market.billing.domain.DeveloperPayout;
import ai.wukong.market.developer.DeveloperContext;
import ai.wukong.market.developer.domain.Developer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/** Developer revenue analytics (M5) — behind the developer publish key. */
@RestController
@RequestMapping("/api/dev/v1")
public class DeveloperAnalyticsController {

    private final BillingService billing;

    public DeveloperAnalyticsController(BillingService billing) {
        this.billing = billing;
    }

    public record PayoutView(Long id, long amountCents, String currency, String note, Instant createdAt) {
        static PayoutView of(DeveloperPayout p) {
            return new PayoutView(p.getId(), p.getAmountCents(), p.getCurrency(), p.getNote(), p.getCreatedAt());
        }
    }

    @GetMapping("/analytics")
    public BillingService.DeveloperRevenue analytics(HttpServletRequest request) {
        Developer dev = DeveloperContext.require(request);
        return billing.revenue(dev.getId());
    }

    @GetMapping("/payouts")
    public List<PayoutView> payouts(HttpServletRequest request) {
        Developer dev = DeveloperContext.require(request);
        return billing.payouts(dev.getId()).stream().map(PayoutView::of).toList();
    }
}
