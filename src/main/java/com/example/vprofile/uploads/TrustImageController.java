package com.example.vprofile.uploads;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.vprofile.common.AdminAccess;

// Admin-only upload for the homepage trust-section tiles (colleges,
// companies, workshop photos). Follows the same convention as the
// existing profile-pic / video uploads: write under a relative
// uploads/ dir (anchored at the app's working directory, which is the
// Hostinger web root, so files survive redeploys since those only
// overwrite the WAR) and hand back a hardcoded wezume.in URL -- there
// is no Spring resource handler involved, the web server serves
// uploads/** as static files directly.
@RestController
@RequestMapping("/api/uploads")
public class TrustImageController {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "svg");
    private static final long MAX_BYTES = 5L * 1024 * 1024; // 5MB, well under the global 50MB multipart limit

    @PostMapping("/image")
    public ResponseEntity<?> uploadImage(@RequestParam("file") MultipartFile file) {
        if (!AdminAccess.isAdmin()) {
            return AdminAccess.forbidden();
        }
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "No file provided."));
        }
        if (file.getSize() > MAX_BYTES) {
            return ResponseEntity.badRequest().body(Map.of("message", "Image must be under 5MB."));
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest().body(Map.of("message", "Only image files are allowed."));
        }
        String original = file.getOriginalFilename();
        String extension = (original != null && original.contains("."))
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase()
                : "";
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Unsupported image type: " + extension));
        }

        try {
            File directory = new File(TrustImageStorage.UPLOAD_DIR);
            if (!directory.exists()) {
                directory.mkdirs();
            }
            String fileName = UUID.randomUUID() + "." + extension;
            // transferTo() resolves a relative File against the servlet
            // container's multipart temp dir, not the app's working
            // directory -- resolve to an absolute path first, same as
            // VideoService.saveUploadedFile does.
            File destFile = new File(TrustImageStorage.UPLOAD_DIR + fileName).getAbsoluteFile();
            file.transferTo(destFile);
            return ResponseEntity.ok(Map.of("url", TrustImageStorage.PUBLIC_BASE_URL + fileName));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(Map.of("message", "Upload failed: " + e.getMessage()));
        }
    }
}
