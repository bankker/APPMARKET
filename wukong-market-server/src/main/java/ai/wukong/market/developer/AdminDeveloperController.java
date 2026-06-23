package ai.wukong.market.developer;

import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.developer.domain.DeveloperRepository;
import ai.wukong.market.developer.dto.DevViews;
import ai.wukong.market.error.ApiException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Operator/admin onboarding for developers (M3) — behind the admin token (see AdminAuthFilter).
 * This is how a developer gets their first publish key (the dev API itself requires a key).
 */
@RestController
@RequestMapping("/api/admin/v1/developers")
public class AdminDeveloperController {

    private final DeveloperRepository developers;
    private final DeveloperApiKeyService keys;

    public AdminDeveloperController(DeveloperRepository developers, DeveloperApiKeyService keys) {
        this.developers = developers;
        this.keys = keys;
    }

    public record RegisterDeveloperRequest(String id, String name, String email,
                                           boolean verified, boolean official) {
    }

    public record RegisteredDeveloper(DevViews.DeveloperView developer, DevViews.IssuedKeyView firstKey) {
    }

    @GetMapping
    public List<DevViews.DeveloperView> list() {
        return developers.findAll().stream().map(DevViews.DeveloperView::of).toList();
    }

    /** Register a developer and issue their first publish key (plaintext returned ONCE). */
    @PostMapping
    @Transactional
    public RegisteredDeveloper register(@RequestBody RegisterDeveloperRequest req) {
        if (req.id() == null || req.id().isBlank() || req.name() == null || req.name().isBlank()) {
            throw ApiException.invalidRequest("id and name are required");
        }
        if (developers.existsById(req.id())) {
            throw ApiException.conflict("developer already exists: " + req.id());
        }
        Developer d = new Developer();
        d.setId(req.id());
        d.setName(req.name());
        d.setEmail(req.email());
        d.setVerified(req.verified());
        d.setOfficial(req.official());
        developers.save(d);

        DeveloperApiKeyService.IssuedKey issued = keys.issue(d.getId(), "initial publish key");
        return new RegisteredDeveloper(DevViews.DeveloperView.of(d),
                new DevViews.IssuedKeyView(issued.record().getId(), issued.record().getName(),
                        issued.plaintext(), issued.record().getKeyPrefix(), issued.record().getScopes()));
    }

    /** Issue an additional key for an existing developer. */
    @PostMapping("/{developerId}/keys")
    public DevViews.IssuedKeyView issueKey(@PathVariable String developerId,
                                           @RequestParam(defaultValue = "publish key") String name) {
        developers.findById(developerId)
                .orElseThrow(() -> ApiException.notFound("developer not found: " + developerId));
        DeveloperApiKeyService.IssuedKey issued = keys.issue(developerId, name);
        return new DevViews.IssuedKeyView(issued.record().getId(), issued.record().getName(),
                issued.plaintext(), issued.record().getKeyPrefix(), issued.record().getScopes());
    }
}
