package com.ims.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 客户端真实 IP 解析（防 XFF 伪造，配合生产 nginx 的 X-Real-IP 透传）。
 *
 * 优先信任 CDN 回源时盖的 X-Real-IP（客户端无法伪造，CDN 会覆写），
 * 仅当无 X-Real-IP（如裸域直连源站且未过 CDN）时，才回退 X-Forwarded-For 最左非 unknown 值，
 * 最后回退 remoteAddr。
 *
 * ⚠️ 彻底防伪造需配合源站防火墙仅放 CDN 回源 IP + 裸域也接入 CDN，使所有流量都经 CDN 盖章。
 *
 * 抽成工具类的原因：点赞/阅读量/反馈三处限流都依赖它，复制多份必然漂移
 * （本项目已因「配置双份」吃过 drift 的亏）。
 */
public final class ClientIpUtil {

    private ClientIpUtil() {
    }

    public static String resolve(HttpServletRequest request) {
        String real = request.getHeader("X-Real-IP");
        if (real != null && !real.isBlank() && !"unknown".equalsIgnoreCase(real.trim())) {
            return real.trim();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            for (String part : forwarded.split(",")) {
                String p = part.trim();
                if (!p.isEmpty() && !"unknown".equalsIgnoreCase(p)) {
                    return p;
                }
            }
        }
        return request.getRemoteAddr();
    }
}
