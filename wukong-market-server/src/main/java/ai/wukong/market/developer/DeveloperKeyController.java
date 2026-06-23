package ai.wukong.market.developer;

import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.developer.dto.DevViews;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Manage additional publish keys for the authenticated developer (M3). */
@RestController
@RequestMapping("/api/dev/v1/keys")
public class DeveloperKeyController {

    private final DeveloperApiKeyService keys;

    public DeveloperKeyController(DeveloperApiKeyService keys) {
        this.keys = keys;
    }

    @GetMapping
    public List<DevViews.KeyView> list(HttpServletRequest request) {
        Developer dev = DeveloperContext.require(request);
        return keys.list(dev.getId()).stream().map(DevViews.KeyView::of).toList();
    }

    /** Create a new key; the plaintext is returned ONCE. */
    @PostMapping
    public DevViews.IssuedKeyView create(HttpServletRequest request,
                                         @RequestParam(defaultValue = "publish key") String name) {
        Developer dev = DeveloperContext.require(request);
        DeveloperApiKeyService.IssuedKey issued = keys.issue(dev.getId(), name);
        return new DevViews.IssuedKeyView(issued.record().getId(), issued.record().getName(),
                issued.plaintext(), issued.record().getKeyPrefix(), issued.record().getScopes());
    }

    @DeleteMapping("/{keyId}")
    public void revoke(HttpServletRequest request, @PathVariable String keyId) {
        Developer dev = DeveloperContext.require(request);
        keys.revoke(dev.getId(), keyId);
    }
}
