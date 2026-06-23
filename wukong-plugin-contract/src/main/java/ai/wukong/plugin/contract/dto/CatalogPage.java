package ai.wukong.plugin.contract.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Paged catalog response (§2.1): {@code { items, page, size, total }}.
 * {@code page} is 1-based (per the contract example).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CatalogPage {
    private List<CatalogItem> items;
    private int page;
    private int size;
    private long total;
}
