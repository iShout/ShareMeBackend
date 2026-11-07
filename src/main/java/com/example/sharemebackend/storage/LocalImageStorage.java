package com.example.sharemebackend.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

@Component
public class LocalImageStorage {
    private static final Logger log = LoggerFactory.getLogger(LocalImageStorage.class);
    private static final long MAX_SIZE = 2L * 1024 * 1024;
    private final Path root;
    @Autowired
    private Environment env;

    public LocalImageStorage(
            @Value("${app.upload.root}")
            String directory
    ){
        this.root =  Path.of(directory).toAbsolutePath().normalize();
    }

    // 保存图片到本地，并返回路径key
    public String save(ImageSavingType type,Long ownId, MultipartFile file){
        if(file.isEmpty()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"图片不能为空");
        }
        boolean postImage = type == ImageSavingType.POST;
        int maxDimension = postImage ? 4096 : 2048;
        if(file.getSize() > MAX_SIZE){
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE,"图片不能超过2MB");
        }

        String extension = imageExtension(file, maxDimension);
        String prefix;
        switch (type){
            case AVATAR -> prefix = env.getProperty("app.upload.avatar");
            case POST -> prefix = env.getProperty("app.upload.posts");
            default -> throw new IllegalArgumentException("不正确的存储图片类型");
        }

        String key = prefix + "/" + ownId + "/" + UUID.randomUUID() + "." + extension;

        Path destination = resolve(key);
        log.debug(key);

        try{
            Files.createDirectories(destination.getParent());
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, destination);
            }
            return key;
        } catch (IOException failure){
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "图片保存失败",
                    failure
            );
        }

    }

    // 存储头像图片
    public String saveAvatarImage(Long userId,MultipartFile file){
        return save(ImageSavingType.AVATAR,userId,file);
    }

    // 存储帖子图片
    public String savePostImage(Long postId,MultipartFile file){
        return save(ImageSavingType.POST,postId,file);
    }

    // 读取图片
    public Resource load(String key){
        Path path = resolve(key);
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "图片不存在");
        }

        return new FileSystemResource(path);
    }

    public void delete(String key) {
        if (key == null) {
            return;
        }

        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException | RuntimeException failure) {
            log.warn("图片清理失败 key={}", key, failure);
        }
    }

    private String imageExtension(MultipartFile file, int maxDimension) {
        try (InputStream source = file.getInputStream();
             var input = ImageIO.createImageInputStream(source)) {

            if (input == null) {
                throw badImage();
            }

            var readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw badImage();
            }

            var reader = readers.next();

            try {
                String extension = switch (
                        reader.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "png" -> "png";
                    case "jpeg", "jpg" -> "jpg";
                    default -> throw badImage();
                };

                reader.setInput(input);

                if (reader.getWidth(0) > maxDimension
                        || reader.getHeight(0) > maxDimension) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "图片宽高不能超过 " + maxDimension + " 像素"
                    );
                }

                reader.read(0);
                return extension;
            } finally {
                reader.dispose();
            }
        } catch (IOException failure) {
            throw badImage();
        }
    }

    // 图片错误
    private ResponseStatusException badImage() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "请上传有效的 PNG 或 JPEG 图片"
        );
    }

    // 解析图片的key为路径。
    private Path resolve(String key) {
        Path path = root.resolve(key).normalize();

        if (!path.startsWith(root)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "文件路径无效");
        }

        return path;
    }
}
