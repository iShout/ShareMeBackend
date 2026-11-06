package com.example.sharemebackend.controller;

import com.example.sharemebackend.dto.images.ImageReadResult;
import com.example.sharemebackend.dto.posts.PostImageResponse;
import com.example.sharemebackend.dto.posts.SyncPostImagesRequest;
import com.example.sharemebackend.dto.posts.UploadPostImageRequest;
import com.example.sharemebackend.services.ImageSavingService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/posts")
public class PostImageController {
    private final ImageSavingService imageSavingService;

    public PostImageController(ImageSavingService imageSavingService) {
        this.imageSavingService = imageSavingService;
    }

    @PostMapping(
            value = "/{postId}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<PostImageResponse> uploadPostImage(
            @PathVariable Long postId,
            @Valid @ModelAttribute UploadPostImageRequest request
    ) {
        PostImageResponse response = imageSavingService.uploadPostImage(
                postId,
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping(
            value = "/{postId}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public List<PostImageResponse> updatePostImages(
            @PathVariable Long postId,
            @Valid @RequestPart("request") SyncPostImagesRequest request,
            @RequestPart(value = "newFiles", required = false)
            List<MultipartFile> newFiles
    ) {
        return imageSavingService.updatePostImages(postId, request, newFiles);
    }

    @GetMapping("/{postId}/images")
    public List<PostImageResponse> listPostImages(
            @PathVariable Long postId
    ) {
        return imageSavingService.listPostImages(postId);
    }

    @GetMapping("/{postId}/images/{imageId}")
    public ResponseEntity<Resource> loadPostImage(
            @PathVariable Long postId,
            @PathVariable Long imageId
    ) {
        ImageReadResult result = imageSavingService.loadPostImage(postId, imageId);

        return ResponseEntity.ok()
                .contentType(
                        MediaTypeFactory.getMediaType(result.resource())
                                .orElse(MediaType.APPLICATION_OCTET_STREAM)
                )
                .cacheControl(result.cacheControl())
                .eTag(result.etag())
                .varyBy(HttpHeaders.AUTHORIZATION)
                .body(result.resource());
    }
}
