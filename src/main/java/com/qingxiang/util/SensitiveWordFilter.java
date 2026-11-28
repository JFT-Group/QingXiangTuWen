package com.qingxiang.util;

import java.util.Set;

/**
 * 本地敏感词过滤器。评论命中即拒绝，不落库。
 */
public final class SensitiveWordFilter {

    private static final Set<String> WORDS = Set.of("广告", "加微信", "代购", "垃圾");

    private SensitiveWordFilter() {
    }

    /**
     * 判断文本是否命中敏感词。
     * 忽略大小写和空白，避免简单绕过。
     */
    public static boolean contains(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String normalized = text.toLowerCase().replaceAll("\\s+", "");
        for (String word : WORDS) {
            if (normalized.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
