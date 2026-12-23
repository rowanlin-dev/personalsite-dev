package com.ims.service;

import com.ims.entity.Feedback;
import com.ims.entity.PageBean;
import com.ims.entity.PageQuery;
import com.ims.mapper.FeedbackMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FeedbackService {

    /** 合法类型枚举，与前端展示映射一致 */
    private static final List<String> TYPES = List.of("issue", "feature", "question", "other");

    private static final int TITLE_MAX = 100;
    private static final int CONTENT_MAX = 2000;
    private static final int CONTACT_MAX = 120;
    private static final int PAGE_MAX = 40;

    @Autowired
    private FeedbackMapper feedbackMapper;

    /**
     * 提交反馈。校验失败抛 IllegalArgumentException（由 GlobalExceptionHandler 转 JSON）。
     * 调用方负责限流与蜜罐。
     */
    public boolean submit(Feedback feedback) {
        if (feedback == null) {
            throw new IllegalArgumentException("请求参数不合法");
        }

        String title = trim(feedback.getTitle());
        if (title.isEmpty()) {
            throw new IllegalArgumentException("标题不能为空");
        }
        if (title.length() > TITLE_MAX) {
            throw new IllegalArgumentException("标题最多 " + TITLE_MAX + " 字");
        }

        String content = trim(feedback.getContent());
        if (content.isEmpty()) {
            throw new IllegalArgumentException("详细描述不能为空");
        }
        // 超长明确拒绝，不静默截断：截断会让用户以为全文已提交
        if (content.length() > CONTENT_MAX) {
            throw new IllegalArgumentException("详细描述最多 " + CONTENT_MAX + " 字（当前 " + content.length() + " 字）");
        }

        String contact = trim(feedback.getContact());
        if (contact.length() > CONTACT_MAX) {
            throw new IllegalArgumentException("联系方式最多 " + CONTACT_MAX + " 字");
        }

        String type = trim(feedback.getType());
        if (!TYPES.contains(type)) {
            type = Feedback.TYPE_OTHER;
        }

        String page = trim(feedback.getPage());
        if (page.isEmpty() || page.length() > PAGE_MAX) {
            page = "default";
        }

        feedback.setTitle(title);
        feedback.setContent(content);
        feedback.setContact(contact.isEmpty() ? null : contact);
        feedback.setType(type);
        feedback.setPage(page);
        feedback.setUserAgent(truncate(feedback.getUserAgent(), 255));
        feedback.setIp(truncate(feedback.getIp(), 64));

        return feedbackMapper.insert(feedback) > 0;
    }

    public PageBean<Feedback> findPage(PageQuery query, String page, String type, Integer status) {
        PageBean<Feedback> bean = new PageBean<>();
        String safePage = (page == null || page.isBlank()) ? null : page.trim();
        String safeType = (type == null || type.isBlank()) ? null : type.trim();
        if (safeType != null && !TYPES.contains(safeType)) {
            safeType = null;
        }

        long total = feedbackMapper.count(safePage, safeType, status);
        int offset = (query.getPage() - 1) * query.getSize();
        // ponytail: 后台列表固定按 id 倒序（Mapper 内写死），故此处忽略 sortField/sortOrder
        List<Feedback> list = feedbackMapper.findPage(safePage, safeType, status, offset, query.getSize());

        bean.setTotal(total);
        bean.setPage(query.getPage());
        bean.setSize(query.getSize());
        bean.setList(list);
        return bean;
    }

    public boolean updateStatus(Integer id, Integer status) {
        if (id == null || status == null || (status != 0 && status != 1)) {
            return false;
        }
        return feedbackMapper.updateStatus(id, status) > 0;
    }

    public boolean delete(Integer id) {
        return id != null && feedbackMapper.deleteById(id) > 0;
    }

    /** 未处理条数，用于后台菜单角标（供未来使用） */
    public long countPending() {
        Long n = feedbackMapper.count(null, null, 0);
        return n == null ? 0 : n;
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() > max ? s.substring(0, max) : s;
    }
}
