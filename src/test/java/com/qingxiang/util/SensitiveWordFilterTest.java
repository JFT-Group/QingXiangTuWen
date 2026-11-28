package com.qingxiang.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 敏感词过滤器单元测试。
 */
class SensitiveWordFilterTest {

    /** 普通内容不命中 */
    @Test
    void normalContentPasses() {
        assertFalse(SensitiveWordFilter.contains("这是一条正常评论"));
    }

    /** 命中敏感词 */
    @Test
    void sensitiveWordRejected() {
        assertTrue(SensitiveWordFilter.contains("加微信聊"));
    }

    /** 敏感词中间有空白也能命中 */
    @Test
    void whitespaceDoesNotBypass() {
        assertTrue(SensitiveWordFilter.contains("加 微 信"));
    }

    /** 空文本不命中 */
    @Test
    void blankPasses() {
        assertFalse(SensitiveWordFilter.contains("   "));
        assertFalse(SensitiveWordFilter.contains(null));
    }
}
