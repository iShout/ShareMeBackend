package com.example.sharemebackend.search;

import com.example.sharemebackend.entity.Post;
import com.example.sharemebackend.entity.PostRagSync;
import com.example.sharemebackend.mappers.PostRagSyncMapper;
import com.example.sharemebackend.mappers.PostsMapper;
import jakarta.validation.constraints.Null;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class PostIndexSyncJob implements ApplicationRunner {
    private final PostVectorService postVectorService;
    private final PostRagSyncMapper postRagSyncMapper;
    private final PostsMapper postsMapper;
    private static final Logger log =
            LoggerFactory.getLogger(PostIndexSyncJob.class);

    private final AtomicBoolean running = new AtomicBoolean(false);

    public PostIndexSyncJob(
            PostVectorService postVectorService,
            PostRagSyncMapper postRagSyncMapper,
            PostsMapper postsMapper
    ) {
        this.postRagSyncMapper = postRagSyncMapper;
        this.postVectorService = postVectorService;
        this.postsMapper = postsMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        synchronize();
    }

    @Scheduled(
            cron = "${app.rag.sync-cron:0 0 3 * * *}",
            zone = "Asia/Shanghai"
    )
    public void synchronize() {
        if (!running.compareAndSet(false, true)) {
            log.info("已有帖子向量同步任务正在执行，跳过本次触发");
            return;
        }

        try {
            log.info("开始扫描帖子向量同步状态");

            synchronizePosts();
            cleanOrphanedVectors();

            log.info("帖子向量同步扫描结束，单帖失败信息请查看错误日志");
        } catch (Exception exception) {
            log.error("本轮帖子向量同步任务中断", exception);
        } finally {
            running.set(false);
        }
    }

    private void synchronizePosts() {
        long afterPostId = 0L;

        while (true) {
            List<PostIndexSourceRow> batch =
                    postsMapper.findIndexSourcesAfter(afterPostId);

            if (batch.isEmpty()) {
                break;
            }

            for (PostIndexSourceRow row : batch) {
                try {
                    PostRagSync state =
                            postRagSyncMapper.selectById(row.postId());

                    switch (row.status()) {
                        case PUBLISHED -> {
                            PostSourceRow source = row.toSourceRow();
                            String hash =
                                    postVectorService.fingerprint(source);

                            if (state != null
                                    && hash.equals(state.getContentHash())) {
                                continue;
                            }

                            postRagSyncMapper.saveState(
                                    row.postId(),
                                    null
                            );

                            postVectorService.replace(source);

                            postRagSyncMapper.saveState(
                                    row.postId(),
                                    hash
                            );
                        }

                        case DRAFT, DELETED -> {
                            if (state == null) {
                                continue;
                            }

                            postRagSyncMapper.saveState(
                                    row.postId(),
                                    null
                            );

                            postVectorService.delete(row.postId());
                            postRagSyncMapper.deleteById(row.postId());
                        }
                    }
                } catch (Exception exception) {
                    log.error(
                            "帖子向量同步失败，postId={}",
                            row.postId(),
                            exception
                    );
                }
            }

            afterPostId = batch.get(batch.size() - 1).postId();
        }
    }

    private void cleanOrphanedVectors() {
        long afterPostId = 0L;

        while (true) {
            List<Long> postIds =
                    postRagSyncMapper.findOrphanedPostIdsAfter(
                            afterPostId
                    );

            if (postIds.isEmpty()) {
                break;
            }

            for (Long postId : postIds) {
                try {
                    postVectorService.delete(postId);
                    postRagSyncMapper.deleteById(postId);
                } catch (Exception exception) {
                    log.error(
                            "清理已物理删除帖子的向量失败，postId={}",
                            postId,
                            exception
                    );
                }
            }

            afterPostId = postIds.get(postIds.size() - 1);
        }
    }
}
