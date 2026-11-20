package com.petclinic.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.entity.SysNotification;

import java.util.List;

/**
 * 站内消息与提醒服务接口
 */
public interface NotificationService extends IService<SysNotification> {

    /**
     * 发送站内通知消息
     */
    boolean sendNotification(Long userId, Long ownerId, String title, String content, String type);

    /**
     * 标记单条消息为已读
     */
    boolean markRead(Long notificationId);

    /**
     * 标记某用户全部未读消息为已读
     */
    boolean markAllRead(Long userId);

    /**
     * 获取用户未读消息列表
     */
    List<SysNotification> getUnreadList(Long userId);

    /**
     * 分页查询用户所有消息列表
     */
    IPage<SysNotification> getUserNotificationPage(Long userId, int pageNum, int pageSize);
}
