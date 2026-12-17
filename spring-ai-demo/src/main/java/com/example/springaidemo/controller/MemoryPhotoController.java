package com.example.springaidemo.controller;

import com.example.springaidemo.common.Result;
import com.example.springaidemo.entity.MemoryPhoto;
import com.example.springaidemo.service.MemoryPhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** 时光相册接口：/api/photos */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/photos")
public class MemoryPhotoController {

    private final MemoryPhotoService service;

    @GetMapping
    public Result<List<MemoryPhoto>> list() {
        return Result.ok(service.list());
    }

    /** 上传照片：multipart/form-data */
    @PostMapping("/upload")
    public ResponseEntity<Result<MemoryPhoto>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "photoDate", required = false) String photoDate,
            @RequestParam(value = "note", required = false) String note) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Result.ok(service.upload(title, photoDate, note, file)));
    }

    /** 读取图片字节，给 <img src> 直接用 */
    @GetMapping("/image/{id}")
    public ResponseEntity<Resource> image(@PathVariable long id) {
        MemoryPhoto photo = service.get(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .body(service.imageResource(photo));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
