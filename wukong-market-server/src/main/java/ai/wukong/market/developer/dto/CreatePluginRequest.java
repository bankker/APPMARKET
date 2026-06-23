package ai.wukong.market.developer.dto;

/** Developer request to register a new plugin listing (M3). */
public record CreatePluginRequest(
        String pluginId,
        String name,
        String summary,
        String description,
        String category,
        String type,                 // PluginType code (e.g. ai_app); derives trustTier
        String iconUrl,
        String pricingModel,         // free | one_time | subscription
        Long pricingAmountCents,
        String pricingCurrency,
        String pricingPeriod,
        Integer pricingTrialDays) {
}
