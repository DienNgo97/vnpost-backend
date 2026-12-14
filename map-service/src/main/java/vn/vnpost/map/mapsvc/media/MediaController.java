package vn.vnpost.map.mapsvc.media;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import vn.vnpost.map.common.web.NotFoundException;
import vn.vnpost.map.mapsvc.user.CurrentUser;

/**
 * Upload flow: 1) POST /api/media/uploads returns a presigned PUT URL, 2) the client PUTs the file
 * to MinIO, 3) the client sends the media id with its place, review or suggestion.
 */
@RestController
@RequestMapping("/api/media")
public class MediaController {

    private final MediaService media;
    private final MediaRepository repository;
    private final MediaStorage storage;
    private final CurrentUser currentUser;

    public MediaController(MediaService media, MediaRepository repository, MediaStorage storage, CurrentUser currentUser) {
        this.media = media;
        this.repository = repository;
        this.storage = storage;
        this.currentUser = currentUser;
    }

    @PostMapping("/uploads")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public MediaService.UploadTicket createUpload(@Valid @RequestBody UploadRequest body) {
        return media.createUpload(currentUser.requireId(), body.contentType(), body.sizeBytes());
    }

    /** Redirects to a short-lived download URL for attached media. */
    @GetMapping("/{id}")
    public ResponseEntity<Void> download(@PathVariable long id) {
        Media m = repository.findById(id)
                .filter(x -> x.getStatus() == Media.Status.ATTACHED)
                .orElseThrow(() -> new NotFoundException("Media " + id + " not found"));
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(storage.downloadUrl(m.getObjectKey()))).build();
    }

    public record UploadRequest(@NotBlank String contentType, @Positive long sizeBytes) {
    }
}
