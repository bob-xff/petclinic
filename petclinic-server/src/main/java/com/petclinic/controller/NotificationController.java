package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.SysNotification;
import com.petclinic.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 站内消息与提醒控制器 (叫号通知/疫苗到期/复诊提醒)
 */
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * 获取用户所有站内通知列表
     */
    @GetMapping(value = {"", "/my"})
    public Result<PageResult<SysNotification>> getUserNotifications(
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        if (userId == null) {
            userId = 1L;
        }
        IPage<SysNotification> page = notificationService.getUserNotificationPage(userId, pageNum, pageSize);
        return Result.ok(PageResult.of(page));
    }

    /**
     * 获取未读消息数量
     */
    @GetMapping("/unread-count")
    public Result<Integer> getUnreadCount(@RequestParam(required = false) Long userId) {
        if (userId == null) {
            userId = 1L;
        }
        List<SysNotification> unreadList = notificationService.getUnreadList(userId);
        return Result.ok(unreadList != null ? unreadList.size() : 0);
    }

    /**
     * 获取未读消息列表
     */
    @GetMapping("/unread")
    public Result<List<SysNotification>> getUnreadNotifications(@RequestParam(required = false) Long userId) {
        if (userId == null) {
            userId = 1L;
        }
        List<SysNotification> unreadList = notificationService.getUnreadList(userId);
        return Result.ok(unreadList);
    }

    /**
     * 标记单条通知为已读
     */
    @PutMapping("/{id}/read")
    public Result<Boolean> markAsRead(@PathVariable Long id) {
        boolean marked = notificationService.markRead(id);
        return Result.ok("已标记为已读", marked);
    }

    /**
     * 批量将用户所有消息置为已读
     */
    @PutMapping("/read-all")
    public Result<Boolean> markAllAsRead(@RequestParam Long userId) {
        boolean marked = notificationService.markAllRead(userId);
        return Result.ok("全部消息已标记为已读", marked);
    }
}
