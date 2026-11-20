package com.petclinic.websocket;

import com.petclinic.dto.QueueScreenVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * 门诊叫号与大屏 WebSocket 实时广播处理器 (STOMP 协议)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QueueWebSocketHandler {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 广播大屏全量刷新事件 (3 诊室呼叫状态 + 候诊列表)
     * 客户端订阅端点: /topic/screen
     */
    public void broadcastScreenUpdate(QueueScreenVO screenData) {
        log.info("推送叫号大屏实时数据: {}", screenData);
        messagingTemplate.convertAndSend("/topic/screen", screenData);
    }

    /**
     * 广播特定诊室当前叫号语音/文字提醒
     * 客户端订阅端点: /topic/room/{roomNo}
     */
    public void broadcastRoomCall(String roomNo, Object callPayload) {
        log.info("向诊室 [{}] 广播叫号事件: {}", roomNo, callPayload);
        messagingTemplate.convertAndSend("/topic/room/" + roomNo, callPayload);
    }

    /**
     * 广播某科室候诊队列发生变动 (新签到/过号/完成)
     * 客户端订阅端点: /topic/queue/{deptId}
     */
    public void broadcastQueueChange(Long deptId, Object queuePayload) {
        log.info("向科室 [{}] 广播队列变动: {}", deptId, queuePayload);
        messagingTemplate.convertAndSend("/topic/queue/" + deptId, queuePayload);
    }

    /**
     * 点对点推送个人消息通知
     */
    public void sendToUser(Long userId, Object payload) {
        log.info("向用户 [{}] 推送私信: {}", userId, payload);
        messagingTemplate.convertAndSendToUser(String.valueOf(userId), "/queue/notifications", payload);
    }
}
