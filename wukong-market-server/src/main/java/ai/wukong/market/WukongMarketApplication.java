package ai.wukong.market;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * WukongMarket — centralized control plane (marketplace) for the AI CRM plugin platform.
 * Implements the server side of {@code docs/INTEGRATION_CONTRACT.md} (v1).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class WukongMarketApplication {
    public static void main(String[] args) {
        SpringApplication.run(WukongMarketApplication.class, args);
    }
}
