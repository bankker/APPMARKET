package ai.wukong.market.security;

import ai.wukong.market.developer.DeveloperApiKeyAuthFilter;
import ai.wukong.market.developer.DeveloperApiKeyService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers the bearer-auth filters scoped to their path prefixes. The filters are plain (not
 * {@code @Component}) so they apply ONLY to these patterns, never globally.
 */
@Configuration
public class SecurityFilterConfig {

    @Bean
    public FilterRegistrationBean<DeveloperApiKeyAuthFilter> developerKeyFilter(
            DeveloperApiKeyService keys, ObjectMapper mapper) {
        FilterRegistrationBean<DeveloperApiKeyAuthFilter> reg =
                new FilterRegistrationBean<>(new DeveloperApiKeyAuthFilter(keys, mapper));
        reg.addUrlPatterns("/api/dev/v1/*");
        reg.setOrder(10);
        return reg;
    }

    @Bean
    public FilterRegistrationBean<AdminAuthFilter> adminFilter(
            WukongAdminProperties props, ObjectMapper mapper) {
        FilterRegistrationBean<AdminAuthFilter> reg =
                new FilterRegistrationBean<>(new AdminAuthFilter(props, mapper));
        reg.addUrlPatterns("/api/admin/v1/*");
        reg.setOrder(11);
        return reg;
    }
}
