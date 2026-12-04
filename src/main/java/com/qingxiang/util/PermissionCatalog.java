package com.qingxiang.util;

import com.qingxiang.vo.CapabilityVO;
import com.qingxiang.vo.PermissionVO;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 权限码目录：账号页的能力卡片、授予页的勾选矩阵都从这里取文案，避免前后端各写一套中文字。
 */
public final class PermissionCatalog {

    private static final Map<String, CapabilityVO> BY_CODE = new LinkedHashMap<>();
    private static final Map<String, String> GROUP_BY_CODE = new LinkedHashMap<>();
    private static final Map<String, String> SHORT_BY_CODE = new LinkedHashMap<>();
    private static final List<CapabilityVO> READER = List.of(
            new CapabilityVO("浏览发现", "看已发布的图文，按分类和关键词找内容"),
            new CapabilityVO("点赞收藏", "喜欢就点亮，收藏随时回看"),
            new CapabilityVO("评论回复", "参与讨论，支持一层回复"),
            new CapabilityVO("关注作者", "在关注流里追更"),
            new CapabilityVO("站内通知", "审核、评论、点赞等提醒"));

    static {
        BY_CODE.put("article:create", new CapabilityVO("发布图文", "发布文本、多图或单视频内容，先存草稿"));
        BY_CODE.put("article:update", new CapabilityVO("编辑图文", "修改自己的内容，已发布编辑后重新送审"));
        BY_CODE.put("article:delete", new CapabilityVO("删除图文", "移除自己的内容，不再出现在信息流"));
        BY_CODE.put("article:submit", new CapabilityVO("提交审核", "把草稿送审，或从待审队列撤回"));
        BY_CODE.put("article:review", new CapabilityVO("审核图文", "通过或驳回待审内容，并写明理由"));
        BY_CODE.put("article:batch", new CapabilityVO("批量审核", "一次处理多条待审内容，失败项保持原状"));
        BY_CODE.put("article:unpublish", new CapabilityVO("下架与上架", "下架不合规内容，处理后可重新上架"));
        BY_CODE.put("comment:manage", new CapabilityVO("评论治理", "隐藏或删除违规评论"));
        BY_CODE.put("category:manage", new CapabilityVO("分类管理", "维护多级分类、排序与启停"));
        BY_CODE.put("user:manage", new CapabilityVO("用户管理", "查询账号、调整角色、停用或删除"));
        BY_CODE.put("log:view", new CapabilityVO("查看日志", "按时间、操作人、动作查治理记录"));
        GROUP_BY_CODE.put("article:create", "内容");
        GROUP_BY_CODE.put("article:update", "内容");
        GROUP_BY_CODE.put("article:delete", "内容");
        GROUP_BY_CODE.put("article:submit", "内容");
        GROUP_BY_CODE.put("article:review", "审核");
        GROUP_BY_CODE.put("article:batch", "审核");
        GROUP_BY_CODE.put("article:unpublish", "审核");
        GROUP_BY_CODE.put("comment:manage", "评论");
        GROUP_BY_CODE.put("category:manage", "分类");
        GROUP_BY_CODE.put("user:manage", "账号");
        GROUP_BY_CODE.put("log:view", "日志");
        SHORT_BY_CODE.put("article:create", "发布");
        SHORT_BY_CODE.put("article:update", "编辑");
        SHORT_BY_CODE.put("article:delete", "删除");
        SHORT_BY_CODE.put("article:submit", "送审");
        SHORT_BY_CODE.put("article:review", "审核");
        SHORT_BY_CODE.put("article:batch", "批量");
        SHORT_BY_CODE.put("article:unpublish", "上下架");
        SHORT_BY_CODE.put("comment:manage", "评论");
        SHORT_BY_CODE.put("category:manage", "分类");
        SHORT_BY_CODE.put("user:manage", "账号");
        SHORT_BY_CODE.put("log:view", "日志");
    }

    /** 列表里的短标签（2–3 字），保证权限列一行放得下；完整说明走 title。 */
    public static String shortName(String code) {
        return SHORT_BY_CODE.getOrDefault(code, code);
    }

    /** 完整中文名，如「发布图文」。 */
    public static String nameOf(String code) {
        CapabilityVO capability = BY_CODE.get(code);
        return capability == null ? code : capability.getTitle();
    }

    /** 账号列表用的权限标签：短标签在前，完整名给 title。 */
    public static List<String> shortNames(java.util.Collection<String> codes) {
        List<String> list = new ArrayList<>();
        if (codes == null) {
            return list;
        }
        for (String code : codes) {
            list.add(shortName(code));
        }
        return list;
    }

    /** 全部可授予的权限码，顺序固定，供授予页按分组渲染。 */
    public static List<String> allCodes() {
        return List.copyOf(BY_CODE.keySet());
    }

    public static boolean isKnown(String code) {
        return code != null && BY_CODE.containsKey(code);
    }

    public static String groupOf(String code) {
        return GROUP_BY_CODE.getOrDefault(code, "其他");
    }

    /** 授予页用的目录项：granted 表示目标账号当前是否持有。 */
    public static List<PermissionVO> describeAll(java.util.Collection<String> granted) {
        List<PermissionVO> list = new ArrayList<>();
        BY_CODE.forEach((code, capability) -> list.add(new PermissionVO(code,
                capability.getTitle(), capability.getDescription(), groupOf(code),
                granted != null && granted.contains(code))));
        return list;
    }

    private PermissionCatalog() {
    }

    /**
     * 没有任何管理权限码时，展示阅读者日常能做的事；否则只展示这个角色多出来的能力。
     */
    public static List<CapabilityVO> describe(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return READER;
        }
        List<CapabilityVO> result = new ArrayList<>();
        BY_CODE.forEach((code, capability) -> {
            if (codes.contains(code)) {
                result.add(capability);
            }
        });
        return result.isEmpty() ? READER : result;
    }
}
