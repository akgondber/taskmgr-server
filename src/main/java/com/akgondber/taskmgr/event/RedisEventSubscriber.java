package com.akgondber.taskmgr.event;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.akgondber.taskmgr.dto.BoardEvent;

import tools.jackson.databind.ObjectMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedisEventSubscriber implements MessageListener {
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private final Map<Long, List<SseEmitter>> emittersByOrg = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long organizationId) {
        SseEmitter emitter = new SseEmitter(0L);
        emittersByOrg.computeIfAbsent(organizationId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        Runnable cleanup = () -> removeEmitter(organizationId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());

        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
        } catch (IOException e) {
            removeEmitter(organizationId, emitter);
        }

        return emitter;
    }

    public void publish(BoardEvent event) {
        try {
            String channel = "org:" + event.organizationId() + ":events";
            String json = objectMapper.writeValueAsString(event);
            redisTemplate.convertAndSend(channel, json);
        } catch (Exception e) {
            log.error("Failed to publish event to Redis", e);
        }
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String json = new String(message.getBody());
            BoardEvent event = objectMapper.readValue(json, BoardEvent.class);

            List<SseEmitter> emitters = emittersByOrg.get(event.organizationId());
            if (emitters == null || emitters.isEmpty()) return;

            for (SseEmitter emitter : emitters) {
                try {
                    emitter.send(SseEmitter.event()
                            .name("board-event")
                            .data(json));
                } catch (IOException e) {
                    removeEmitter(event.organizationId(), emitter);
                }
            }
        } catch (Exception e) {
            log.error("Error processing Redis Pub/Sub message", e);
        }
    }

    private void removeEmitter(Long orgId, SseEmitter emitter) {
        List<SseEmitter> list = emittersByOrg.get(orgId);
        if (list != null) {
            list.remove(emitter);
        }
    }
}
