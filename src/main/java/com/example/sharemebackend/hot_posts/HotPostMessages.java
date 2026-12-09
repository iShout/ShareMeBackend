package com.example.sharemebackend.hot_posts;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.sharemebackend.dto.posts.CachedPostDetail;
import com.example.sharemebackend.entity.MessageEventType;
import com.example.sharemebackend.entity.MessageOutbox;
import com.example.sharemebackend.entity.MessageStatus;
import com.example.sharemebackend.mappers.MessageOutboxMapper;
import com.example.sharemebackend.mappers.PostsMapper;
import com.example.sharemebackend.messaging.MessageService;
import com.example.sharemebackend.notifications.NotificationMessages;
import com.example.sharemebackend.notifications.NotificationService;
import com.example.sharemebackend.notifications.payloads.NotificationPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Configuration(proxyBeanMethods = false)
public class HotPostMessages {
    public static final String QUEUE = "shareme.hot_posts";
    public static final String DEAD_QUEUE = QUEUE + ".dead";
    private static final Logger log = LoggerFactory.getLogger(HotPostMessages.class);

    private final MessageOutboxMapper mapper;
    private final RabbitTemplate rabbit;
    private final JsonMapper jsonMapper;
    private final HotPostService hotPostService;
    private final PostsMapper postsMapper;

    public HotPostMessages(
            MessageOutboxMapper mapper,
            RabbitTemplate rabbit,
            JsonMapper jsonMapper,
            HotPostService hotPostService,
            PostsMapper postsMapper
    ) {
        this.mapper = mapper;
        this.rabbit = rabbit;
        this.jsonMapper = jsonMapper;
        this.hotPostService = hotPostService;
        this.postsMapper = postsMapper;
    }

    @Bean
    Declarables hotPostsQueues() {
        return new Declarables(
                QueueBuilder.durable(QUEUE)
                        .deadLetterExchange("")
                        .deadLetterRoutingKey(DEAD_QUEUE)
                        .build(),
                QueueBuilder.durable(DEAD_QUEUE).build()
        );
    }

    @Async
    @TransactionalEventListener
    public void afterCommit(MessageService.OutboxCreated event) {
        publish(event.id());
    }

    @Scheduled(fixedDelay = 5000)
    public void retryPending() {
        var pending = mapper.selectList(new LambdaQueryWrapper<MessageOutbox>()
                .select(MessageOutbox::getId)
                .eq(MessageOutbox::getStatus, MessageStatus.PENDING)
                .eq(MessageOutbox::getEventType, MessageEventType.HOT_POSTS)
                .orderByAsc(MessageOutbox::getId)
                .last("LIMIT 20"));

        for (var row : pending) {
            if (!publish(row.getId())) {
                break;
            }
        }
    }

    @RabbitListener(queues = QUEUE, concurrency = "1")
    public void consume(String body) {
        long eventId = Long.parseLong(body);
        var row = mapper.selectById(eventId);
        if (row == null || row.getEventType() != MessageEventType.HOT_POSTS
                || row.getProcessedAt() != null) {
            return;
        }

        var payload = jsonMapper.readValue(row.getPayload(), HotPostPayload.class);
        if (payload.postId() <= 0) {
            throw new IllegalArgumentException("索引消息缺少有效的 postId");
        }

        switch (payload.action()){
            case ADD -> hotPostService.addHotIfChecked(payload.postId());
            case UPDATE -> {
               CachedPostDetail detail =  postsMapper.getCachedPostFields(payload.postId());
                hotPostService.cacheDetailIfHot(detail);
            }
            case DELETE -> hotPostService.removeHotPost(payload.postId());
        }


        mapper.update(new LambdaUpdateWrapper<MessageOutbox>()
                .eq(MessageOutbox::getId, eventId)
                .set(MessageOutbox::getProcessedAt, LocalDateTime.now()));
    }


    private synchronized boolean publish(long eventId) {
        var row = mapper.selectById(eventId);
        if (row == null || row.getEventType() != MessageEventType.HOT_POSTS || row.getStatus() != MessageStatus.PENDING) {
            return true;
        }

        // 相当于发送给消息队列的回执单。用于确认消息是否正确加入到消息队列中
        var correlation = new CorrelationData();
        try {
            rabbit.convertAndSend("", QUEUE, Long.toString(eventId), correlation);
            var confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (!confirm.ack() || correlation.getReturned() != null) {
                log.warn("RabbitMQ 未确认投递或消息无法路由，eventId={}", eventId);
                return false;
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception exception) {
            log.warn("Outbox 投递失败，eventId={}", eventId, exception);
            return false;
        }

        mapper.update(new LambdaUpdateWrapper<MessageOutbox>()
                .eq(MessageOutbox::getId, eventId)
                .eq(MessageOutbox::getStatus, MessageStatus.PENDING)
                .set(MessageOutbox::getStatus, MessageStatus.PUBLISHED)
                .set(MessageOutbox::getPublishedAt, LocalDateTime.now()));
        return true;
    }

}

