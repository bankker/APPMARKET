package ai.wukong.market.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds {@code wukong.storage.*} (object storage for plugin artifacts). */
@ConfigurationProperties(prefix = "wukong.storage")
public class WukongStorageProperties {

    /** {@code s3} (S3/MinIO) or {@code memory} (tests/dev without a bucket). */
    private String type = "s3";
    private String endpoint = "http://localhost:9000";
    private String region = "us-east-1";
    private String bucket = "wukong-artifacts";
    private String accessKey = "minioadmin";
    private String secretKey = "minioadmin";
    /** MinIO needs path-style access; real S3 typically does not. */
    private boolean pathStyleAccess = true;
    /** Create the bucket on startup if missing (convenient for dev). */
    private boolean autoCreateBucket = true;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public boolean isPathStyleAccess() {
        return pathStyleAccess;
    }

    public void setPathStyleAccess(boolean pathStyleAccess) {
        this.pathStyleAccess = pathStyleAccess;
    }

    public boolean isAutoCreateBucket() {
        return autoCreateBucket;
    }

    public void setAutoCreateBucket(boolean autoCreateBucket) {
        this.autoCreateBucket = autoCreateBucket;
    }
}
