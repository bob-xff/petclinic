package com.petclinic.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.entity.SysNotification;
import com.petclinic.mapper.SysNotificationMapper;
import com.petclinic.service.NotificationService;
import com.petclinic.websocket.QueueWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 站内消息与提醒服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl extends ServiceImpl<SysNotificationMapper, SysNotification> implements NotificationService {

    private final QueueWebSocketHandler queueWebSocketHandler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean sendNotification(Long userId, Long ownerId, String title, String content, String type) {
        SysNotification notification = SysNotification.builder()
                .userId(userId)
                .title(title)
                .content(content)
                .type(type)
                .isRead(0)
                .build();
        save(notification);

        // 如果用户在线，尝试单播推送 WebSocket 消息
        if (userId != null) {
            try {
                queueWebSocketHandler.sendToUser(userId, notification);
            } catch (Exception e) {
                log.debug("WebSocket单播通知跳过: {}", e.getMessage());
            }
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markRead(Long notificationId) {
        return lambdaUpdate()
                .set(SysNotification::getIsRead, 1)
                .eq(SysNotification::getId, notificationId)
                .update();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean markAllRead(Long userId) {
        return lambdaUpdate()
                .set(SysNotification::getIsRead, 1)
                .eq(SysNotification::getUserId, userId)
                .eq(SysNotification::getIsRead, 0)
                .update();
    }

    @Override
    public List<SysNotification> getUnreadList(Long userId) {
        return lambdaQuery()
                .eq(SysNotification::getUserId, userId)
                .eq(SysNotification::getIsRead, 0)
                .orderByDesc(SysNotification::getId)
                .list();
    }

    @Override
    public IPage<SysNotification> getUserNotificationPage(Long userId, int pageNum, int pageSize) {
        Page<SysNotification> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysNotification> query = new LambdaQueryWrapper<>();
        if (userId != null) {
            query.eq(SysNotification::getUserId, userId);
        }
        query.orderByDesc(SysNotification::getId);
        return page(page, query);
    }
}
