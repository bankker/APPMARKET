package ai.wukong.market.storage;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory artifact storage for tests and {@code wukong.storage.type=memory} dev runs. */
@Component
@ConditionalOnProperty(name = "wukong.storage.type", havingValue = "memory")
public class InMemoryArtifactStorage implements ArtifactStorage {

    private final Map<String, StoredArtifact> store = new ConcurrentHashMap<>();

    @Override
    public void put(String key, byte[] content, String contentType) {
        store.put(key, new StoredArtifact(content.clone(), contentType));
    }

    @Override
    public Optional<StoredArtifact> get(String key) {
        return Optional.ofNullable(store.get(key));
    }

    @Override
    public boolean exists(String key) {
        return store.containsKey(key);
    }
}
