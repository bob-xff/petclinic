package com.petclinic.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket STOMP 消息配置 (支持 3 诊室叫号广播与大屏即时推送)
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // 服务端推送前缀: /topic 为广播消息 (如大屏/诊室叫号)，/queue 为单播私信 (如个人通知)
        registry.enableSimpleBroker("/topic", "/queue");
        // 客户端发送消息至服务端的路由前缀
        registry.setApplicationDestinationPrefixes("/app");
        // 用户点对点推送前缀
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 注册 STOMP 连接端点 /ws/queue，兼容普通 WebSocket 与 SockJS 降级
        registry.addEndpoint("/ws/queue")
                .setAllowedOriginPatterns("*");

        registry.addEndpoint("/ws/queue")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }
}
