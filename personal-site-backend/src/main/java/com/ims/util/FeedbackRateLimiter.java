package com.ims.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 匿名反馈防刷限流器（纯内存，单机部署够用）。
 *
 * ponytail: 内存态单机限流。多实例部署时各算各的，届时换 Redis 计数器，
 * 接口保持不变（都是「传入 ip，返回 null 或提示文案」）。
 *
 * 四层防线（蜜罐由 Controller 负责，本类不管）：
 * 1) 会话冷却：同一 session 60s 内只能成功 1 条，挡手抖连点；
 * 2) IP + 页面冷却：同 IP 对同一页面 10 分钟内最多 3 条，挡单人刷某一项目；
 * 3) IP 滑窗：同 IP 1 小时最多 10 条，挡脚本遍历所有项目；
 * 4) 参数非法直接拒绝（不占配额）。
 *
 * 并发安全：ConcurrentHashMap + 每 key 同步块；定时清理过期条目防内存泄漏。
 */
@Component
public class FeedbackRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(FeedbackRateLimiter.class);

    /** 同一 session 的提交冷却（毫秒） */
    private static final long SESSION_COOLDOWN_MS = 60 * 1000L;

    /** 同一 IP 对同一页面的冷却（毫秒） */
    private static final long PAGE_COOLDOWN_MS = 10 * 60 * 1000L;

    /** 同一 IP 对同一页面在冷却期内允许的条数 */
    private static final int PAGE_MAX_IN_COOLDOWN = 3;

    /** IP 全局滑窗时长（毫秒） */
    private static final long IP_WINDOW_MS = 60 * 60 * 1000L;

    /** IP 滑窗内最大提交条数 */
    private static final int IP_MAX_PER_WINDOW = 10;

    /** 清理周期（毫秒） */
    private static final long CLEANUP_INTERVAL_MS = 10 * 60 * 1000L;

    /** key = sessionId -> 最近一次成功提交时间戳 */
    private final Map<String, Long> sessionCooldown = new ConcurrentHashMap<>();

    /** key = ip + ":" + page -> 冷却窗口内的提交时间戳队列 */
    private final Map<String, Deque<Long>> pageWindow = new ConcurrentHashMap<>();

    /** key = ip -> 滑窗内的提交时间戳队列 */
    private final Map<String, Deque<Long>> ipWindow = new ConcurrentHashMap<>();

    private final ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "feedback-rate-limiter-cleaner");
        t.setDaemon(true);
        return t;
    });

    public FeedbackRateLimiter() {
        cleaner.scheduleWithFixedDelay(this::cleanup, CLEANUP_INTERVAL_MS, CLEANUP_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    /**
     * 检查并记录一次提交。通过返回 null；被限流返回用户可读提示。
     *
     * @param sessionId 会话 id（可为 null，为空则跳过会话层）
     * @param ip        客户端真实 IP
     * @param page      来源页面 slug
     */
    public String checkAndRecord(String sessionId, String ip, String page) {
        if (ip == null || ip.isBlank()) {
            return "参数不合法";
        }
        long now = System.currentTimeMillis();
        String safePage = (page == null || page.isBlank()) ? "default" : page;

        // 防线 1：会话冷却
        if (sessionId != null && !sessionId.isBlank()) {
            Long last = sessionCooldown.get(sessionId);
            if (last != null && now - last < SESSION_COOLDOWN_MS) {
                long remainSec = Math.max(1, (SESSION_COOLDOWN_MS - (now - last) + 999) / 1000);
                return "刚提交过，请 " + remainSec + " 秒后再试";
            }
        }

        // 防线 2：IP + 页面冷却窗口（10 分钟内最多 3 条）
        String pageKey = ip + ":" + safePage;
        Deque<Long> pageQ = pageWindow.computeIfAbsent(pageKey, k -> new ArrayDeque<>());
        synchronized (pageQ) {
            while (!pageQ.isEmpty() && now - pageQ.peekFirst() > PAGE_COOLDOWN_MS) {
                pageQ.pollFirst();
            }
            if (pageQ.size() >= PAGE_MAX_IN_COOLDOWN) {
                return "对该项目的反馈太频繁，请稍后再试";
            }
        }

        // 防线 3：IP 全局限流（1 小时最多 10 条）
        Deque<Long> ipQ = ipWindow.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (ipQ) {
            while (!ipQ.isEmpty() && now - ipQ.peekFirst() > IP_WINDOW_MS) {
                ipQ.pollFirst();
            }
            if (ipQ.size() >= IP_MAX_PER_WINDOW) {
                return "提交过于频繁，请 1 小时后再试";
            }
        }

        // 三层都通过，统一记账
        if (sessionId != null && !sessionId.isBlank()) {
            sessionCooldown.put(sessionId, now);
        }
        synchronized (pageQ) {
            pageQ.addLast(now);
        }
        synchronized (ipQ) {
            ipQ.addLast(now);
        }
        return null;
    }

    /**
     * 周期清理过期条目，防内存无限增长。
     */
    private void cleanup() {
        try {
            long now = System.currentTimeMillis();
            sessionCooldown.entrySet().removeIf(e -> now - e.getValue() > SESSION_COOLDOWN_MS);
            pageWindow.entrySet().removeIf(e -> {
                Deque<Long> q = e.getValue();
                synchronized (q) {
                    while (!q.isEmpty() && now - q.peekFirst() > PAGE_COOLDOWN_MS) {
                        q.pollFirst();
                    }
                    return q.isEmpty();
                }
            });
            ipWindow.entrySet().removeIf(e -> {
                Deque<Long> q = e.getValue();
                synchronized (q) {
                    while (!q.isEmpty() && now - q.peekFirst() > IP_WINDOW_MS) {
                        q.pollFirst();
                    }
                    return q.isEmpty();
                }
            });
        } catch (Exception ex) {
            log.warn("反馈限流清理失败（不影响功能）", ex);
        }
    }
}
