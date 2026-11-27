package com.petclinic.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.entity.SysNotification;
import com.petclinic.security.SecurityUtils;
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

    private Long resolveEffectiveUserId(Long requestedUserId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (SecurityUtils.isOwner() || requestedUserId == null) {
            if (currentUserId == null) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED);
            }
            return currentUserId;
        }
        return requestedUserId;
    }

    @GetMapping(value = {"", "/my"})
    public Result<PageResult<SysNotification>> getUserNotifications(
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        Long effectiveUserId = resolveEffectiveUserId(userId);
        IPage<SysNotification> page = notificationService.getUserNotificationPage(effectiveUserId, pageNum, pageSize);
        return Result.ok(PageResult.of(page));
    }

    @GetMapping("/unread-count")
    public Result<Integer> getUnreadCount(@RequestParam(required = false) Long userId) {
        Long effectiveUserId = resolveEffectiveUserId(userId);
        List<SysNotification> unreadList = notificationService.getUnreadList(effectiveUserId);
        return Result.ok(unreadList != null ? unreadList.size() : 0);
    }

    @GetMapping("/unread")
    public Result<List<SysNotification>> getUnreadNotifications(@RequestParam(required = false) Long userId) {
        Long effectiveUserId = resolveEffectiveUserId(userId);
        List<SysNotification> unreadList = notificationService.getUnreadList(effectiveUserId);
        return Result.ok(unreadList);
    }

    @PutMapping("/{id:\\d+}/read")
    public Result<Boolean> markAsRead(@PathVariable Long id) {
        SysNotification notif = notificationService.getById(id);
        if (notif != null && SecurityUtils.isOwner()) {
            Long currentUserId = SecurityUtils.getCurrentUserId();
            if (currentUserId == null || !currentUserId.equals(notif.getUserId())) {
                throw new BusinessException(ErrorCode.FORBIDDEN);
            }
        }
        boolean marked = notificationService.markRead(id);
        return Result.ok("已标记为已读", marked);
    }

    @PutMapping("/read-all")
    public Result<Boolean> markAllAsRead(@RequestParam(required = false) Long userId) {
        Long effectiveUserId = resolveEffectiveUserId(userId);
        boolean marked = notificationService.markAllRead(effectiveUserId);
        return Result.ok("全部消息已标记为已读", marked);
    }
}
