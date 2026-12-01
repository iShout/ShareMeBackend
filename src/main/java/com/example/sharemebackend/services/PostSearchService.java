package com.example.sharemebackend.services;

import com.example.sharemebackend.dto.search.PostEvidence;
import com.example.sharemebackend.mappers.PostsMapper;
import com.example.sharemebackend.search.PostSourceRow;
import com.example.sharemebackend.search.PostVectorService;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PostSearchService {
    private final PostVectorService postVectorService;
    private final PostsMapper postsMapper;

    public PostSearchService(
            PostVectorService postVectorService,
            PostsMapper postsMapper
    ) {
        this.postVectorService = postVectorService;
        this.postsMapper = postsMapper;
    }

    public List<PostEvidence> search(String query) {
        List<Document> hits = postVectorService.search(query);
        if (hits.isEmpty()) {
            return List.of();
        }
        Map<Long, PostSourceRow> postMap = new HashMap<>();

        List<Long> hitPostids = new ArrayList<>();
        for (Document hit : hits) {
            Map<String, Object> metadata = hit.getMetadata();
            long postId = Long.parseLong(
                    (String) metadata.get("post_id")
            );
            hitPostids.add(postId);
        }

        List<PostSourceRow> hitPostSources = postsMapper.findPublishedSourcesByIds(hitPostids);
        for (PostSourceRow hps : hitPostSources) {
            postMap.put(hps.postId(), hps);
        }

        List<PostEvidence> results = new ArrayList<>();
        Set<Long> evidenceIds = new HashSet<>();

        for (Document hit : hits) {
            // 最多只取5条记录
            if(results.size() >= 5 ){
                break;
            }

            Map<String, Object> metadata = hit.getMetadata();
            long postId = Long.parseLong(
                    (String) metadata.get("post_id")
            );
            String indexedHash = (String) metadata.get("content_hash");

            PostSourceRow postSource = postMap.get(postId);
            // 帖子已被标记，不再次被标记
            if(evidenceIds.contains(postId)){
                continue;
            }
            // 确保帖子是published等可被查询的状态
            if (postSource == null) {
                continue;
            }

            // 确保Qdrant和Mysql的正文保持一致
            if (!postVectorService.fingerprint(postSource).equals(indexedHash)) {
                continue;
            }

            // 确保正文不为空
            String content = hit.getText();
            if (content == null || content.isBlank()) {
                continue;
            }

            String excerpt = content.substring(
                    0,
                    Math.min(140, content.length())
            );

           PostEvidence resultRow = new PostEvidence(String.valueOf(postId),postSource.title(),content,excerpt);
           results.add(resultRow);
           evidenceIds.add(postId);
        }

        return results;
    }
}
