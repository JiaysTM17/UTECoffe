package com.utecoffe.service.impl;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.utecoffe.service.CloudinaryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class CloudinaryServiceImpl implements CloudinaryService {

    private static final long MAX_IMAGE_SIZE_BYTES = 5L * 1024L * 1024L; // 5 MB
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif"
    );

    @Autowired
    private Cloudinary cloudinary;

    @Override
    public String uploadFile(MultipartFile file, String folder) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Không thể tải lên tập tin rỗng");
        }
        if (file.getSize() > MAX_IMAGE_SIZE_BYTES) {
            throw new IllegalArgumentException("Kích thước ảnh vượt quá giới hạn tối đa 5MB");
        }

        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT).trim() : "";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Định dạng tập tin không được hỗ trợ (chỉ chấp nhận JPEG, PNG, WEBP, GIF)");
        }

        byte[] bytes = file.getBytes();
        if (!hasValidImageMagicBytes(bytes)) {
            throw new IllegalArgumentException("Nội dung nhị phân của tập tin không phải ảnh hợp lệ (Magic-Byte mismatch)");
        }

        String safeFolder = sanitizeFolderName(folder);

        Map<?, ?> uploadResult = uploadWithTransientRetry(bytes, safeFolder);

        Object secureUrl = uploadResult != null ? uploadResult.get("secure_url") : null;
        if (secureUrl == null) {
            throw new IOException("Cloudinary không trả về đường dẫn ảnh hợp lệ");
        }
        return secureUrl.toString();
    }

    private Map<?, ?> uploadWithTransientRetry(byte[] bytes, String safeFolder) throws IOException {
        int maxAttempts = 2;
        IOException lastEx = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return cloudinary.uploader().upload(bytes, ObjectUtils.asMap(
                        "folder", "utecoffe/" + safeFolder,
                        "resource_type", "image",
                        "timeout", 15000
                ));
            } catch (IOException ex) {
                lastEx = ex;
                if (attempt < maxAttempts) {
                    try {
                        Thread.sleep(300L * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw ex;
                    }
                }
            }
        }
        throw lastEx != null ? lastEx : new IOException("Cloudinary upload failed");
    }

    @Override
    public void deleteFile(String publicId) throws IOException {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        cloudinary.uploader().destroy(publicId.trim(), ObjectUtils.emptyMap());
    }

    /** Verifies binary magic-byte headers for JPEG, PNG, GIF, and RIFF/WEBP images. */
    public static boolean hasValidImageMagicBytes(byte[] data) {
        if (data == null || data.length < 12) return false;
        // JPEG: FF D8 FF
        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return true;
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((data[0] & 0xFF) == 0x89 && data[1] == 0x50 && data[2] == 0x4E && data[3] == 0x47) {
            return true;
        }
        // GIF87a / GIF89a: 47 49 46 38
        if (data[0] == 0x47 && data[1] == 0x49 && data[2] == 0x46 && data[3] == 0x38) {
            return true;
        }
        // WEBP: "RIFF" .... "WEBP"
        if (data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return true;
        }
        return false;
    }

    public static String sanitizeFolderName(String rawFolder) {
        if (rawFolder == null || rawFolder.isBlank()) return "general";
        String cleaned = rawFolder.trim().replaceAll("[^a-zA-Z0-9_-]", "");
        if (cleaned.isEmpty()) return "general";
        return cleaned.length() > 32 ? cleaned.substring(0, 32) : cleaned;
    }
}
