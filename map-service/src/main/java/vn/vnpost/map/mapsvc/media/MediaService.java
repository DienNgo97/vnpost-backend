package vn.vnpost.map.mapsvc.media;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Limits: images up to 5 MB (JPEG, PNG, WebP), short videos up to 30 MB (MP4, WebM). */
@Service
public class MediaService {

    static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    static final long MAX_VIDEO_BYTES = 30L * 1024 * 1024;
    static final int MAX_PER_ITEM = 10;

    private static final Map<String, String> IMAGE_TYPES = Map.of("image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");
    private static final Map<String, String> VIDEO_TYPES = Map.of("video/mp4", "mp4", "video/webm", "webm");

    private final MediaRepository repository;
    private final MediaStorage storage;

    public MediaService(MediaRepository repository, MediaStorage storage) {
        this.repository = repository;
        this.storage = storage;
    }

    @Transactional
    public UploadTicket createUpload(long userId, String contentType, long sizeBytes) {
        MediaKind kind;
        String ext;
        if (IMAGE_TYPES.containsKey(contentType)) {
            kind = MediaKind.IMAGE;
            ext = IMAGE_TYPES.get(contentType);
            if (sizeBytes > MAX_IMAGE_BYTES) {
                throw new IllegalArgumentException("Image is larger than 5 MB");
            }
        } else if (VIDEO_TYPES.containsKey(contentType)) {
            kind = MediaKind.VIDEO;
            ext = VIDEO_TYPES.get(contentType);
            if (sizeBytes > MAX_VIDEO_BYTES) {
                throw new IllegalArgumentException("Video is larger than 30 MB");
            }
        } else {
            throw new IllegalArgumentException("Unsupported file type: " + contentType);
        }
        if (sizeBytes <= 0) {
            throw new IllegalArgumentException("File is empty");
        }
        String key = "u" + userId + "/" + UUID.randomUUID() + "." + ext;
        Media media = repository.save(new Media(key, contentType, sizeBytes, kind, userId));
        return new UploadTicket(media.getId(), storage.uploadUrl(key), contentType);
    }

    /**
     * Checks that every id belongs to the user and is not yet attached, then attaches them.
     * Must run inside the caller's transaction.
     */
    public void attach(long userId, Collection<Long> mediaIds, Consumer<Media> attach) {
        if (mediaIds == null || mediaIds.isEmpty()) {
            return;
        }
        if (mediaIds.size() > MAX_PER_ITEM) {
            throw new IllegalArgumentException("At most " + MAX_PER_ITEM + " files per item");
        }
        List<Media> found = repository.findByIdInAndOwnerUserIdAndStatus(new HashSet<>(mediaIds), userId, Media.Status.UPLOADING);
        if (found.size() != new HashSet<>(mediaIds).size()) {
            throw new IllegalArgumentException("Unknown or already used media id");
        }
        found.forEach(attach);
    }

    public record UploadTicket(long mediaId, String uploadUrl, String contentType) {
    }
}
