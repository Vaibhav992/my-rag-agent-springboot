package com.airesearch.listener;

import com.airesearch.config.LiveEventsConfig;
import com.airesearch.service.LiveEventService;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration(proxyBeanMethods = false)
public class LiveEventSubscriber {

    @Bean
    RedisMessageListenerContainer liveEventsContainer(
            RedisConnectionFactory connectionFactory, LiveEventService liveEvents) {
        var container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(
                (message, pattern) -> liveEvents.deliverLocally(new String(message.getBody(), StandardCharsets.UTF_8)),
                ChannelTopic.of(LiveEventsConfig.CHANNEL));
        return container;
    }
}
