package ai.wukong.market.developer;

import ai.wukong.market.common.PasswordHasher;
import ai.wukong.market.developer.domain.Developer;
import ai.wukong.market.developer.domain.DeveloperAccount;
import ai.wukong.market.developer.domain.DeveloperAccountRepository;
import ai.wukong.market.developer.domain.DeveloperRepository;
import ai.wukong.market.error.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Self-serve developer accounts: register and login with email + password. Both flows hand back a
 * {@code wk_pub} publish key (shown once) that the portal uses as the session credential — reusing
 * the existing key-based dev API, so no separate token system is needed.
 */
@Service
public class DeveloperAuthService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final DeveloperRepository developers;
    private final DeveloperAccountRepository accounts;
    private final DeveloperApiKeyService keys;

    public DeveloperAuthService(DeveloperRepository developers, DeveloperAccountRepository accounts,
                                DeveloperApiKeyService keys) {
        this.developers = developers;
        this.accounts = accounts;
        this.keys = keys;
    }

    /** Result of register/login: the developer identity + a one-time {@code wk_pub} session key. */
    public record AuthResult(String developerId, String name, String email, String apiKey) {
    }

    @Transactional
    public AuthResult register(String email, String password, String name) {
        if (email == null || !EMAIL.matcher(email).matches()) {
            throw ApiException.invalidRequest("请填写有效邮箱");
        }
        if (password == null || password.length() < 8) {
            throw ApiException.invalidRequest("密码至少 8 位");
        }
        if (name == null || name.isBlank()) {
            throw ApiException.invalidRequest("请填写开发者/团队名称");
        }
        if (accounts.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("该邮箱已注册");
        }

        String developerId = "dev_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        Developer d = new Developer();
        d.setId(developerId);
        d.setName(name);
        d.setEmail(email);
        d.setVerified(false);
        d.setOfficial(false);
        developers.save(d);

        DeveloperAccount account = new DeveloperAccount();
        account.setDeveloperId(developerId);
        account.setEmail(email);
        account.setPasswordHash(PasswordHasher.hash(password));
        accounts.save(account);

        DeveloperApiKeyService.IssuedKey key = keys.issue(developerId, "首把发布密钥");
        return new AuthResult(developerId, name, email, key.plaintext());
    }

    @Transactional
    public AuthResult login(String email, String password) {
        DeveloperAccount account = accounts.findByEmailIgnoreCase(email == null ? "" : email)
                .filter(a -> PasswordHasher.verify(password == null ? "" : password, a.getPasswordHash()))
                .orElseThrow(() -> ApiException.unauthorized("邮箱或密码错误"));
        Developer d = developers.findById(account.getDeveloperId())
                .orElseThrow(() -> ApiException.unauthorized("账号异常，请联系运营"));

        // Mint a fresh session key (the previous plaintext was never stored); old keys remain
        // revocable in the API Key page.
        DeveloperApiKeyService.IssuedKey key = keys.issue(d.getId(), "登录会话密钥");
        return new AuthResult(d.getId(), d.getName(), d.getEmail(), key.plaintext());
    }
}
