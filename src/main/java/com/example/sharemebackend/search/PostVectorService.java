package com.example.sharemebackend.search;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PostVectorService {
    private final VectorStore vectorStore;
    private final String collectionName;
    private final double minScore;
    private final TokenTextSplitter splitter = TokenTextSplitter.builder()
            .withChunkSize(400)
            .withMinChunkSizeChars(100)
            .withMinChunkLengthToEmbed(0)
            .withKeepSeparator(true)
            .withPunctuationMarks(
                    List.of('。', '！', '？', '\n', '.', '!', '?')
            )
            .build();
    public PostVectorService(
            VectorStore vectorStore,
            @Value("${spring.ai.vectorstore.qdrant.collection-name}")
            String collectionName,
            @Value("${app.rag.min-score:0.5}")
            double minScore
    ){
        this.vectorStore = vectorStore;
        this.collectionName = collectionName;
        this.minScore = minScore;
    }

    public List<String> chunks(PostSourceRow post) {
        return splitter.apply(List.of(new Document(post.content())))
                .stream()
                .map(Document::getText)
                .toList();
    }


    public String fingerprint(PostSourceRow post) {
        String input = collectionName + "\nbailian-text-embedding-v4-1024-split400-v1\n"
                + header(post) + post.content();

        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }


    public void replace(PostSourceRow post) {
        List<String> chunks = chunks(post);
        String hash = fingerprint(post);
        List<Document> documents = new ArrayList<>();

        for (int index = 0; index < chunks.size(); index++) {
            String key = collectionName
                    + ":post:" + post.postId()
                    + ":chunk:" + index;

            String id = UUID.nameUUIDFromBytes(
                    key.getBytes(StandardCharsets.UTF_8)
            ).toString();

            documents.add(Document.builder()
                    .id(id)
                    .text(header(post) + chunks.get(index))
                    .metadata(Map.of(
                            "post_id", Long.toString(post.postId()),
                            "category_id", Long.toString(post.categoryId()),
                            "chunk_index", index,
                            "content_hash", hash
                    ))
                    .build());
        }

        delete(post.postId());

        // 百炼 text-embedding-v4 单次请求最多接收 10 段文本。
        for (int start = 0; start < documents.size(); start += 10) {
            int end = Math.min(start + 10, documents.size());
            vectorStore.add(documents.subList(start, end));
        }
    }


    public void delete(long postId) {
        vectorStore.delete("post_id == '" + postId + "'");
    }

    public List<Document> search(String query) {
        return vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(20)
                        .similarityThreshold(minScore)
                        .build()
        );
    }

    private String header(PostSourceRow post) {
        return "标题：" + post.title() + "\n"
                + "分类：" + post.categoryId()
                + " " + post.categoryName() + "\n"
                + "正文：\n";
    }
}
