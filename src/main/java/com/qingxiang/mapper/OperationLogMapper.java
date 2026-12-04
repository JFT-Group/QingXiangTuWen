package com.qingxiang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qingxiang.entity.OperationLog;

public interface OperationLogMapper extends BaseMapper<OperationLog> {

    /** 日志列表：先时间倒序，再按 id 倒序保证同一秒内顺序稳定。 */
    com.baomidou.mybatisplus.core.metadata.IPage<com.qingxiang.vo.OperationLogVO> selectAdminPage(
            com.baomidou.mybatisplus.core.metadata.IPage<com.qingxiang.vo.OperationLogVO> page,
            @org.apache.ibatis.annotations.Param("operatorId") Long operatorId,
            @org.apache.ibatis.annotations.Param("action") String action,
            @org.apache.ibatis.annotations.Param("targetType") String targetType,
            @org.apache.ibatis.annotations.Param("from") java.time.LocalDateTime from,
            @org.apache.ibatis.annotations.Param("to") java.time.LocalDateTime to);
}
