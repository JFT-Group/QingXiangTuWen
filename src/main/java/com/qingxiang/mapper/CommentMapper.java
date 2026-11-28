package com.qingxiang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.qingxiang.entity.Comment;
import com.qingxiang.vo.AdminCommentVO;
import com.qingxiang.vo.CommentVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 评论数据访问：前台列表、回复批量查询、后台治理、逻辑删除与状态更新。
 */
public interface CommentMapper extends BaseMapper<Comment> {

    /** 一级评论分页；只查可见未删 */
    IPage<CommentVO> selectTopLevelPage(IPage<CommentVO> page, @Param("articleId") Long articleId);

    /** 按一级评论 id 批量查回复，避免 N+1 */
    List<CommentVO> selectRepliesByParentIds(@Param("parentIds") List<Long> parentIds);

    /** 新建评论后回查展示字段 */
    CommentVO selectVoById(@Param("id") Long id);

    /** 后台治理分页：按关键词 / 状态 / 文章筛选 */
    IPage<AdminCommentVO> selectAdminPage(IPage<AdminCommentVO> page,
                                           @Param("keyword") String keyword,
                                           @Param("status") Integer status,
                                           @Param("articleId") Long articleId);

    /** 逻辑删除单条评论 */
    int softDeleteById(@Param("id") Long id);

    /** 逻辑删除一级评论及其回复 */
    int softDeleteWithReplies(@Param("id") Long id);

    /** 更新单条评论状态 */
    int updateStatusById(@Param("id") Long id, @Param("status") int status);

    /** 更新一级评论及其回复状态 */
    int updateStatusWithReplies(@Param("id") Long id, @Param("status") int status);

    /** 统计一级评论及其回复中“可见未删”的数量 */
    int countVisibleTree(@Param("id") Long id);

    /** 统计一级评论及其回复中“未删”的数量 */
    int countTree(@Param("id") Long id);
}
