package com.utecoffe.controller.api;

import com.utecoffe.dto.response.ApiResponse;
import com.utecoffe.service.CloudinaryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/uploads")
public class FileUploadController {

    @Autowired
    private CloudinaryService cloudinaryService;

    @PostMapping("/image")
    public ResponseEntity<ApiResponse<Map<String, String>>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "products") String folder) {
        try {
            String imageUrl = cloudinaryService.uploadFile(file, folder);
            Map<String, String> data = new HashMap<>();
            data.put("url", imageUrl);
            String rawName = file != null && file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload";
            String safeName = java.nio.file.Paths.get(rawName).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
            data.put("fileName", safeName);
            return ResponseEntity.ok(ApiResponse.success(data, "Tải lên hình ảnh thành công"));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage()));
        } catch (IOException ex) {
            return ResponseEntity.status(500).body(ApiResponse.error("Lỗi tải lên ảnh từ máy chủ lưu trữ"));
        }
    }
}
