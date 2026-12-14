package vn.vnpost.map.mapsvc.media;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.http.Method;

/** Presigned upload/download URLs for MinIO. Browsers upload straight to MinIO, not through the API. */
@Component
public class MediaStorage {

    private static final Logger log = LoggerFactory.getLogger(MediaStorage.class);

    private final MinioClient client;
    private final MinioProperties props;
    private volatile boolean bucketReady;

    public MediaStorage(MinioProperties props) {
        this.props = props;
        this.client = MinioClient.builder()
                .endpoint(props.endpoint())
                .credentials(nullToEmpty(props.accessKey()), nullToEmpty(props.secretKey()))
                // A fixed region avoids a network round trip when signing URLs.
                .region(props.region())
                .build();
    }

    public String uploadUrl(String objectKey) {
        ensureBucket();
        return presign(Method.PUT, objectKey);
    }

    public String downloadUrl(String objectKey) {
        return presign(Method.GET, objectKey);
    }

    public boolean exists(String objectKey) {
        try {
            client.statObject(StatObjectArgs.builder().bucket(props.bucket()).object(objectKey).build());
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    public void delete(String objectKey) {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(props.bucket()).object(objectKey).build());
        } catch (Exception ex) {
            log.warn("Could not delete {}: {}", objectKey, ex.toString());
        }
    }

    private String presign(Method method, String objectKey) {
        try {
            return client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(method)
                    .bucket(props.bucket())
                    .object(objectKey)
                    .expiry((int) props.urlTtl().toSeconds(), TimeUnit.SECONDS)
                    .build());
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot sign MinIO URL", ex);
        }
    }

    private void ensureBucket() {
        if (bucketReady) {
            return;
        }
        try {
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(props.bucket()).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(props.bucket()).build());
            }
            bucketReady = true;
        } catch (Exception ex) {
            log.warn("MinIO bucket check failed, will retry on next upload: {}", ex.toString());
        }
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
