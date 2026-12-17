package com.example.springaidemo.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.springaidemo.common.BusinessException;
import com.example.springaidemo.entity.MemoryPhoto;
import com.example.springaidemo.mapper.MemoryPhotoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 时光相册业务层：图片存在 uploads/photos，数据库只存元信息 */
@Service
@RequiredArgsConstructor
public class MemoryPhotoService {

    private static final String DIR = "uploads/photos";
    private static final Set<String> ALLOWED = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final long MAX_SIZE = 5 * 1024 * 1024;

    private final MemoryPhotoMapper mapper;

    /**
     * 统一返回图片的绝对存储目录。
     * 关键：MultipartFile.transferTo(File) 收到相对路径时，是按 Tomcat 临时目录解析的，
     * 而 createDirectories 是按 JVM 工作目录解析的——两者不一致会导致
     * "建了目录却保存失败"。这里统一转成绝对路径，让建目录 / 写入 / 读取 / 删除指向同一处。
     */
    private Path photoDir() {
        return Paths.get(DIR).toAbsolutePath().normalize();
    }

    public List<MemoryPhoto> list() {
        return mapper.selectList(new LambdaQueryWrapper<MemoryPhoto>()
                .orderByDesc(MemoryPhoto::getPhotoDate)
                .orderByDesc(MemoryPhoto::getId));
    }

    public MemoryPhoto get(long id) {
        MemoryPhoto photo = mapper.selectById(id);
        if (photo == null) throw new BusinessException(404, "照片不存在");
        return photo;
    }

    public MemoryPhoto upload(String title, String dateText, String note, MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BusinessException("请选择图片");
        if (file.getSize() > MAX_SIZE) throw new BusinessException("图片不能超过 5MB");

        String original = file.getOriginalFilename();
        String ext = (original == null || !original.contains("."))
                ? "" : original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        if (!ALLOWED.contains(ext)) throw new BusinessException("只支持 jpg / png / webp / gif 图片");

        LocalDate date;
        try {
            date = (dateText == null || dateText.isBlank())
                    ? LocalDate.now() : LocalDate.parse(dateText);
        } catch (Exception e) {
            throw new BusinessException("日期格式应为 YYYY-MM-DD");
        }

        // 用随机文件名，避免同名覆盖和路径穿越
        String fileName = UUID.randomUUID() + "." + ext;
        try {
            Path dir = photoDir();
            Files.createDirectories(dir);
            // 传绝对路径，确保写入位置与 createDirectories 创建的位置一致
            file.transferTo(dir.resolve(fileName).toFile());
        } catch (IOException e) {
            throw new BusinessException("图片保存失败：" + e.getMessage());
        }

        MemoryPhoto photo = new MemoryPhoto();
        photo.setTitle(title == null || title.isBlank() ? original : title.trim());
        photo.setPhotoDate(date);
        photo.setNote(note);
        photo.setFileName(fileName);
        photo.setContentType(file.getContentType() == null ? "image/" + ext : file.getContentType());
        mapper.insert(photo);
        // 图片地址依赖数据库生成的 id，所以插入后再回填一次
        photo.setImageUrl("/api/photos/image/" + photo.getId());
        mapper.updateById(photo);
        return photo;
    }

    public void delete(long id) {
        MemoryPhoto photo = get(id);
        mapper.deleteById(id);
        try {
            Files.deleteIfExists(photoDir().resolve(photo.getFileName()));
        } catch (IOException ignored) {
            // 文件删不掉也不影响记录已删除，下次启动不影响功能
        }
    }

    /** 读取图片文件；路径先 normalize，防止 fileName 被篡改后跳出目录 */
    public Resource imageResource(MemoryPhoto photo) {
        Path path = photoDir().resolve(photo.getFileName()).normalize();
        if (!path.toFile().exists()) throw new BusinessException(404, "图片文件不存在");
        return new FileSystemResource(path.toFile());
    }
}
