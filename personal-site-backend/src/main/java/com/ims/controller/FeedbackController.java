package com.ims.controller;

import com.ims.entity.Feedback;
import com.ims.entity.PageBean;
import com.ims.entity.PageQuery;
import com.ims.entity.Result;
import com.ims.service.FeedbackService;
import com.ims.util.ClientIpUtil;
import com.ims.util.FeedbackRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 开源项目反馈接口。
 *
 * ⚠️ /api/feedback/submit 必须在 spring-mvc.xml 的 LoginInterceptor exclude-mapping 中，
 *    否则匿名提交会被 fail-closed 拦截器拦成 401，前端表现成「网络错误」。
 */
@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    /** ⚠️ 类名禁用 Collection/List/Map/Set/Object（MyBatis 别名冲突），本类名 Feedback 无冲突 */

    @Autowired
    private FeedbackService feedbackService;

    @Autowired
    private FeedbackRateLimiter feedbackRateLimiter;

    /**
     * 匿名提交反馈。
     *
     * 蜜罐：真实用户看不到 website 字段，机器人会填 → 直接返回成功但**不落库**。
     * 返回 200 而不是报错，避免爬虫探测出被识破后换策略。
     */
    @PostMapping("/submit")
    public Result<?> submit(@RequestBody Feedback feedback,
                            HttpServletRequest request,
                            HttpSession session) {
        // 蜜罐命中：假装成功（不落库、不透露被识破）
        if (feedback.getWebsite() != null && !feedback.getWebsite().isBlank()) {
            return Result.ok();
        }

        String ip = ClientIpUtil.resolve(request);
        String blocked = feedbackRateLimiter.checkAndRecord(session.getId(), ip, feedback.getPage());
        if (blocked != null) {
            return Result.error(blocked);
        }

        // 覆盖客户端可能伪造的字段，ip/userAgent 以服务端获取为准
        feedback.setIp(ip);
        feedback.setUserAgent(request.getHeader("User-Agent"));
        feedback.setId(null);
        feedback.setStatus(0);

        return feedbackService.submit(feedback) ? Result.ok() : Result.error("提交失败，请稍后再试");
    }

    /**
     * 后台列表。
     *
     * ⚠️ 项目筛选参数用 pageSlug 而不是 page：PageQuery 已有 page（页码）字段，
     * 同名会被 Spring 绑到 PageQuery 上，筛选永远失效且不报错（最难查的那种 bug）。
     */
    @GetMapping("/list")
    public Result<PageBean<Feedback>> list(PageQuery query,
                                           @RequestParam(required = false, name = "pageSlug") String pageSlug,
                                           @RequestParam(required = false, name = "type") String type,
                                           @RequestParam(required = false, name = "status") Integer status) {
        return Result.ok(feedbackService.findPage(query, pageSlug, type, status));
    }

    @PostMapping("/status")
    public Result<?> updateStatus(@RequestParam("id") Integer id, @RequestParam("status") Integer status) {
        return feedbackService.updateStatus(id, status) ? Result.ok() : Result.error("更新失败");
    }

    @PostMapping("/delete")
    public Result<?> delete(@RequestParam("id") Integer id) {
        return feedbackService.delete(id) ? Result.ok() : Result.error("删除失败");
    }

    @GetMapping("/pending-count")
    public Result<Long> pendingCount() {
        return Result.ok(feedbackService.countPending());
    }
}
