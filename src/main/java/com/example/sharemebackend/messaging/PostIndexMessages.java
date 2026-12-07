package com.example.sharemebackend.messaging;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.sharemebackend.entity.MessageEventType;
import com.example.sharemebackend.entity.MessageOutbox;
import com.example.sharemebackend.entity.MessageStatus;
import com.example.sharemebackend.mappers.MessageOutboxMapper;
import com.example.sharemebackend.search.PostSyncService;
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
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@EnableAsync
@Configuration(proxyBeanMethods = false)
public class PostIndexMessages {
    public static final String QUEUE = "shareme.post-index";
    public static final String DEAD_QUEUE = QUEUE + ".dead";
    private static final Logger log = LoggerFactory.getLogger(PostIndexMessages.class);

    private final MessageOutboxMapper mapper;
    private final RabbitTemplate rabbit;
    private final JsonMapper jsonMapper;
    private final PostSyncService postSyncService;

    public PostIndexMessages(
            MessageOutboxMapper mapper,
            RabbitTemplate rabbit,
            JsonMapper jsonMapper,
            PostSyncService postSyncService
    ) {
        this.mapper = mapper;
        this.rabbit = rabbit;
        this.jsonMapper = jsonMapper;
        this.postSyncService = postSyncService;
    }


    // 创建了消息队列实例
    @Bean
    Declarables postIndexQueues() {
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

    @Scheduled(fixedDelay = 30000)
    public void retryPending() {
        var pending = mapper.selectList(new LambdaQueryWrapper<MessageOutbox>()
                .select(MessageOutbox::getId)
                .eq(MessageOutbox::getStatus, MessageStatus.PENDING)
                .eq(MessageOutbox::getEventType, MessageEventType.POST_INDEX_REFRESH)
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
        if (row == null || row.getEventType() != MessageEventType.POST_INDEX_REFRESH
                || row.getProcessedAt() != null) {
            return;
        }

        var payload = jsonMapper.readValue(row.getPayload(), PostPayload.class);
        if (payload.postId() <= 0) {
            throw new IllegalArgumentException("索引消息缺少有效的 postId");
        }

        postSyncService.refresh(payload.postId());
        mapper.update(new LambdaUpdateWrapper<MessageOutbox>()
                .eq(MessageOutbox::getId, eventId)
                .set(MessageOutbox::getProcessedAt, LocalDateTime.now()));
    }


    // 将eventid的msg发送到消息队列中。使用消息队列的name作为关联
    private synchronized boolean publish(long eventId) {
        var row = mapper.selectById(eventId);
        if (row == null || row.getEventType() != MessageEventType.POST_INDEX_REFRESH
                || row.getStatus() != MessageStatus.PENDING) {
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
