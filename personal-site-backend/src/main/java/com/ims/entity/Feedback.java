package com.ims.entity;

/**
 * 开源项目反馈实体。
 *
 * 来源：展示站静态反馈页（/feedback/?p=<slug>）匿名提交。
 * 字段含义见 schema.sql 中 feedback 表注释。
 */
public class Feedback {

    /** 类型英文枚举 → 中文标签的映射（前端只展示中文，库里存英文） */
    public static final String TYPE_ISSUE = "issue";
    public static final String TYPE_FEATURE = "feature";
    public static final String TYPE_QUESTION = "question";
    public static final String TYPE_OTHER = "other";

    private Integer id;
    /** 来源项目 slug（对应反馈页 ?p=），非法值归一为 default */
    private String page;
    private String type;
    private String title;
    private String content;
    /** 选填联系方式：邮箱 / 企微 / 其他 */
    private String contact;
    /** 提交 IP，仅用于排查滥用，不对外展示 */
    private String ip;
    private String userAgent;
    /** 0=待处理 1=已处理 */
    private Integer status;
    private String createTime;

    /**
     * 蜜罐字段（非数据库列）。
     * 真实用户看不到这个输入框；表单机器人会填满所有 input → Controller 判定为垃圾提交。
     * 必须放在实体里才能从 JSON 请求体读到（@RequestParam 读的是查询串，机器人不会填）。
     */
    private String website;

    /**
     * 类型中文标签（派生，不落库）。
     * 后台列表直接展示，避免前端再维护一份映射。
     */
    public String getTypeLabel() {
        if (type == null) {
            return "其他";
        }
        switch (type) {
            case TYPE_ISSUE:
                return "问题反馈";
            case TYPE_FEATURE:
                return "功能建议";
            case TYPE_QUESTION:
                return "使用疑问";
            default:
                return "其他";
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getPage() {
        return page;
    }

    public void setPage(String page) {
        this.page = page;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    /**
     * WRITE_ONLY 而不是 @JsonIgnore：@JsonIgnore 会把反序列化一起关掉，蜜罐就读不到值了。
     * 这里要的是「能从 JSON 读进来、但绝不写回响应」。
     */
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }
}
