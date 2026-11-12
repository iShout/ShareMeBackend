package com.example.sharemebackend.services;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.sharemebackend.dto.images.ImageReadResult;
import com.example.sharemebackend.dto.posts.PostImageResponse;
import com.example.sharemebackend.dto.posts.SyncPostImageItemRequest;
import com.example.sharemebackend.dto.posts.SyncPostImagesRequest;
import com.example.sharemebackend.dto.posts.UploadPostImageRequest;
import com.example.sharemebackend.dto.users.UploadAvatarResponse;
import com.example.sharemebackend.entity.Post;
import com.example.sharemebackend.entity.PostImages;
import com.example.sharemebackend.entity.PostStatus;
import com.example.sharemebackend.entity.User;
import com.example.sharemebackend.exception.PostNotFoundException;
import com.example.sharemebackend.mappers.PostImagesMapper;
import com.example.sharemebackend.mappers.PostsMapper;
import com.example.sharemebackend.mappers.UsersMapper;
import com.example.sharemebackend.security.CurrentUser;
import com.example.sharemebackend.security.CurrentUserProvider;
import com.example.sharemebackend.storage.LocalImageStorage;
import org.springframework.core.io.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ImageSavingService {
    private final UsersMapper usersMapper;
    private final PostImagesMapper postImagesMapper;
    private final CurrentUserProvider currentUserProvider;
    private final PostsMapper postsMapper;
    private final LocalImageStorage storage;

    private record ImageDimensions(
            int width,
            int height
    ) {
    }

    public ImageSavingService(
            UsersMapper usersMapper,
            PostImagesMapper postImagesMapper,
            CurrentUserProvider currentUserProvider,
            LocalImageStorage storage,
            PostsMapper postsMapper
    ) {
        this.usersMapper = usersMapper;
        this.postImagesMapper = postImagesMapper;
        this.currentUserProvider = currentUserProvider;
        this.storage = storage;
        this.postsMapper = postsMapper;
    }

    public UploadAvatarResponse uploadAvatar(MultipartFile file) {
        CurrentUser currentUser = currentUserProvider.getCurrentUser();

        String key = storage.saveAvatarImage(currentUser.id(), file);
        LocalDateTime now = LocalDateTime.now();

        try {
            LambdaUpdateWrapper<User> update = new LambdaUpdateWrapper<User>()
                    .eq(User::getId, currentUser.id())
                    .set(User::getAvatarUrl, key)
                    .set(User::getUpdatedAt, now);

            int successRow = usersMapper.update(null, update);

            if (successRow != 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "更新头像失败");
            }
        } catch (RuntimeException exception) {
            storage.delete(key);
            throw exception;
        }

        return new UploadAvatarResponse(
                currentUser.id(),
                "/user/" + currentUser.id() + "/avatar"
        );
    }

    public ImageReadResult loadAvatar(Long userId) {
        User userRecord = fullRecordUser(userId);
        if (userRecord == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "用户不存在"
            );
        }
        if (userRecord.getAvatarUrl() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "当前用户还没有设置自定义头像");
        }

        CacheControl cacheControl = CacheControl
                .maxAge(Duration.ofMinutes(5))
                .cachePrivate()
                .mustRevalidate();

        return imageReadResult(
                userRecord.getAvatarUrl(),
                cacheControl
        );
    }

    @Transactional
    public PostImageResponse uploadPostImage(
            Long postId,
            UploadPostImageRequest request
    ) {
        getOwnedEditablePost(postId);

        long imageCount = postImagesMapper.selectCount(
                new LambdaQueryWrapper<PostImages>()
                        .eq(PostImages::getPostId, postId)
        );

        if (imageCount >= 9) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "一个帖子最多只能有9张图片"
            );
        }

        boolean sortAlreadyExists =
                postImagesMapper.selectCount(
                        new LambdaQueryWrapper<PostImages>()
                                .eq(PostImages::getPostId, postId)
                                .eq(
                                        PostImages::getSortOrder,
                                        request.sortOrder()
                                )
                ) > 0;

        if (sortAlreadyExists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "当前图片顺序已经被占用"
            );
        }

        ImageDimensions dimensions =
                getImageDimensions(request.file());

        String key = storage.savePostImage(
                postId,
                request.file()
        );

        deleteFileAfterRollback(key);

        PostImages postImage = new PostImages(
                postId,
                key,
                dimensions.width(),
                dimensions.height(),
                request.sortOrder(),
                LocalDateTime.now()
        );

        try {
            postImagesMapper.insert(postImage);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "当前图片顺序已经被占用",
                    exception
            );
        }

        return toPostImageResponse(postImage);
    }

    @Transactional
    public List<PostImageResponse> updatePostImages(
            Long postId,
            SyncPostImagesRequest request,
            List<MultipartFile> newFiles
    ) {
        getOwnedEditablePost(postId);

        List<MultipartFile> files = newFiles == null
                ? List.of()
                : newFiles;

        // 当前post下所有的图片entity
        List<PostImages> existingImages = postImagesMapper.selectList(
                new LambdaQueryWrapper<PostImages>()
                        .eq(PostImages::getPostId, postId)
        );

        // 建立当前数据库图片的kv
        Map<Long, PostImages> existingById = existingImages.stream()
                .collect(Collectors.toMap(PostImages::getId, image -> image));

        //检验web传递过来的参数是否有错
        validateUpdateRequest(request, files, existingById);

        // 对传入的images list进行排序
        List<SyncPostImageItemRequest> sortedItems = request.images().stream()
                .sorted(Comparator.comparingInt(SyncPostImageItemRequest::sortOrder))
                .toList();

        //找出新images里面保留的图片id集合，后续可以删除数据库中没有出现【保留】的图片
        Set<Long> retainedIds = sortedItems.stream()
                .filter(item -> item.imageId() != null)
                .map(SyncPostImageItemRequest::imageId)
                .collect(Collectors.toSet());

        // 从当前数据库有的id，筛选刚刚保留id，剩下的就是需要删掉的id。使用deleteFileAfterCommit登记删除
        existingImages.stream()
                .filter(image -> !retainedIds.contains(image.getId()))
                .forEach(image -> deleteFileAfterCommit(image.getStoragePath()));

        List<PostImages> finalImages = new ArrayList<>();

        for (SyncPostImageItemRequest item : sortedItems) {
            if (item.imageId() != null) {
                PostImages existingImage = existingById.get(item.imageId());
                existingImage.setSortOrder(item.sortOrder());
                finalImages.add(existingImage);
                continue;
            }

            MultipartFile file = files.get(item.newFileIndex());
            ImageDimensions dimensions = getImageDimensions(file);
            String key = storage.savePostImage(postId, file);
            deleteFileAfterRollback(key);

            finalImages.add(new PostImages(
                    postId,
                    key,
                    dimensions.width(),
                    dimensions.height(),
                    item.sortOrder(),
                    LocalDateTime.now()
            ));
        }

        /*
         * sort_order 有唯一约束。先删除元数据再按最终状态插入，
         * 可以直接处理 1 和 2 互换的情况；已有图片文件不会被重写。
         */
        postImagesMapper.delete(
                new LambdaQueryWrapper<PostImages>()
                        .eq(PostImages::getPostId, postId)
        );

        for (PostImages image : finalImages) {
            if (image.getId() == null) {
                postImagesMapper.insert(image);
            } else {
                postImagesMapper.insertWithId(image);
            }
        }

        return finalImages.stream()
                .map(this::toPostImageResponse)
                .toList();
    }

    public List<PostImageResponse> listPostImages(Long postId) {
        getReadablePost(postId);

        return postImagesMapper.selectList(
                        new LambdaQueryWrapper<PostImages>()
                                .eq(PostImages::getPostId, postId)
                                .orderByAsc(PostImages::getSortOrder)
                )
                .stream()
                .map(this::toPostImageResponse)
                .toList();
    }

    public ImageReadResult loadPostImage(Long postId, Long imageId) {
        Post post = getReadablePost(postId);

        PostImages image = postImagesMapper.selectOne(
                new LambdaQueryWrapper<PostImages>()
                        .eq(PostImages::getPostId, postId)
                        .eq(PostImages::getId, imageId)
        );

        if (image == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "帖子图片不存在"
            );
        }

        CacheControl cacheControl;
        if (post.getStatus() == PostStatus.PUBLISHED) {
            cacheControl = CacheControl
                    .maxAge(Duration.ofMinutes(10))
                    .cachePrivate()
                    .mustRevalidate();
        } else {
            cacheControl = CacheControl
                    .noCache()
                    .cachePrivate();
        }


        return imageReadResult(image.getStoragePath(),cacheControl);
    }

    private User fullRecordUser(Long userId) {
        return usersMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getId, userId));
    }


    // 获取图片的长宽像素
    private ImageDimensions getImageDimensions(MultipartFile file) {
        // 先读图片头，完整解码和尺寸限制由 LocalImageStorage 校验。
        try (InputStream source = file.getInputStream();
             var input = ImageIO.createImageInputStream(source)) {
            var readers = input == null ? null : ImageIO.getImageReaders(input);
            if (readers == null || !readers.hasNext()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "无法读取图片尺寸"
                );
            }

            var reader = readers.next();
            try {
                reader.setInput(input);
                return new ImageDimensions(reader.getWidth(0), reader.getHeight(0));
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "读取图片尺寸失败",
                    exception
            );
        }
    }

    private void validateUpdateRequest(
            SyncPostImagesRequest request,
            List<MultipartFile> newFiles,
            Map<Long, PostImages> existingById
    ) {
        Set<Integer> sortOrders = new HashSet<>();

        for (SyncPostImageItemRequest item : request.images()) {
            if (!sortOrders.add(item.sortOrder())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "图片顺序不能重复"
                );
            }

            boolean existingImage = item.imageId() != null;
            boolean newImage = item.newFileIndex() != null;

            if (existingImage == newImage) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "每张图片必须提供 imageId 或 newFileIndex"
                );
            }

            if (existingImage) {
                if (!existingById.containsKey(item.imageId())) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "图片不属于当前帖子"
                    );
                }
                continue;
            }

            int fileIndex = item.newFileIndex();
            if (fileIndex >= newFiles.size()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "newFileIndex 无效"
                );
            }
        }

        for (int expectedSort = 1;
             expectedSort <= request.images().size();
             expectedSort++) {
            if (!sortOrders.contains(expectedSort)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "图片顺序必须从1开始并保持连续"
                );
            }
        }
    }

    private Post getReadablePost(Long postId) {
        Post post = postsMapper.selectById(postId);

        if (post == null || post.getStatus() == PostStatus.DELETED) {
            throw new PostNotFoundException(postId);
        }

        if (post.getStatus() != PostStatus.PUBLISHED) {
            CurrentUser currentUser = currentUserProvider.getCurrentUserOrNull();
            if (currentUser == null || !post.getUserId().equals(currentUser.id())) {
                throw new PostNotFoundException(postId);
            }
        }

        return post;
    }

    private PostImageResponse toPostImageResponse(PostImages image) {
        return new PostImageResponse(
                image.getId(),
                image.getPostId(),
                "/posts/" + image.getPostId() + "/images/" + image.getId(),
                image.getWidth(),
                image.getHeight(),
                image.getSortOrder()
        );
    }

    private void deleteFileAfterRollback(String key) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status != TransactionSynchronization.STATUS_COMMITTED) {
                            storage.delete(key);
                        }
                    }
                }
        );
    }

    // 注册一个监听器，在事务完成后根据key删除本地图片
    private void deleteFileAfterCommit(String key) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        storage.delete(key);
                    }
                }
        );
    }

    private Post getOwnedEditablePost(Long postId) {
        CurrentUser currentUser =
                currentUserProvider.getCurrentUser();

        Post post = postsMapper.selectOne(
                new LambdaQueryWrapper<Post>()
                        .eq(Post::getId, postId)
                        .eq(Post::getUserId, currentUser.id())
        );

        /*
         * 对不存在和不属于当前用户的 Post
         * 都返回 404，避免泄露帖子是否存在。
         */
        if (post == null) {
            throw new PostNotFoundException(postId);
        }

        if (post.getStatus() == PostStatus.DELETED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "已经删除的帖子不能修改图片"
            );
        }

        return post;
    }

    private ImageReadResult imageReadResult(
            String key,
            CacheControl cacheControl
    ) {
        // 检查文件是否存在、可读，并创建 Resource。
        // 当前 storage.load() 不会读取完整图片内容。
        Resource resource = storage.load(key);

        // 使用存储 key 生成稳定版本，不需要读取图片计算摘要。
        String version = DigestUtils.md5DigestAsHex(
                key.getBytes(StandardCharsets.UTF_8)
        );

        // HTTP ETag 使用双引号包围。
        String etag = "\"" + version + "\"";
        return new ImageReadResult(resource, etag, cacheControl);
    }
}
