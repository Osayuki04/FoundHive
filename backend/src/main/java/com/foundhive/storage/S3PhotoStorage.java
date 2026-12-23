package com.foundhive.storage;

import java.net.URI;
import java.time.Duration;

import com.foundhive.config.StorageProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * Lesson 9: keeps photos in S3-style storage.
 *
 * <p>"S3" is Amazon's file storage, and its way of talking (its API) became a standard. SeaweedFS on
 * your computer speaks the same language, so this one class works with both: only the address changes.
 *
 * <p>Think of a bucket as a huge cloakroom. Each file is a coat on a hook, and the key is the
 * number on its ticket.
 */
@Component
public class S3PhotoStorage implements PhotoStorage {

    private static final Logger log = LoggerFactory.getLogger(S3PhotoStorage.class);

    private final S3Client s3;
    private final S3Presigner presigner;
    private final String bucket;

    public S3PhotoStorage(StorageProperties properties) {
        var credentials = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(properties.accessKey(), properties.secretKey()));
        // "Path style" means http://host/bucket/key instead of http://bucket.host/key.
        // SeaweedFS (and most S3 look-alikes) need it.
        var pathStyle = S3Configuration.builder().pathStyleAccessEnabled(true).build();
        this.s3 = S3Client.builder()
                .endpointOverride(URI.create(properties.endpoint()))
                .region(Region.of(properties.region()))
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();
        this.presigner = S3Presigner.builder()
                .endpointOverride(URI.create(properties.linkEndpoint()))
                .region(Region.of(properties.region()))
                .credentialsProvider(credentials)
                .serviceConfiguration(pathStyle)
                .build();
        this.bucket = properties.bucket();
        if (properties.createBucket()) {
            createBucketIfMissing();
        }
    }

    @Override
    public void save(String key, byte[] jpeg) {
        s3.putObject(put -> put.bucket(bucket).key(key).contentType("image/jpeg"), RequestBody.fromBytes(jpeg));
    }

    @Override
    public byte[] load(String key) {
        try {
            return s3.getObjectAsBytes(get -> get.bucket(bucket).key(key)).asByteArray();
        } catch (NoSuchKeyException e) {
            return null;
        }
    }

    @Override
    public void delete(String key) {
        s3.deleteObject(delete -> delete.bucket(bucket).key(key));
    }

    @Override
    public String temporaryLink(String key, Duration lifetime) {
        return presigner.presignGetObject(request -> request
                        .signatureDuration(lifetime)
                        .getObjectRequest(get -> get.bucket(bucket).key(key)))
                .url().toString();
    }

    private void createBucketIfMissing() {
        try {
            s3.headBucket(head -> head.bucket(bucket));
        } catch (NoSuchBucketException e) {
            s3.createBucket(create -> create.bucket(bucket));
            log.info("Created storage bucket {}", bucket);
        }
    }
}
