package ai.wukong.market.billing;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds {@code wukong.billing.*}. */
@ConfigurationProperties(prefix = "wukong.billing")
public class WukongBillingProperties {

    /** Fraction of gross revenue paid to the developer (0..1). Default 70%. */
    private double developerShare = 0.70;

    public double getDeveloperShare() {
        return developerShare;
    }

    public void setDeveloperShare(double developerShare) {
        this.developerShare = developerShare;
    }
}
