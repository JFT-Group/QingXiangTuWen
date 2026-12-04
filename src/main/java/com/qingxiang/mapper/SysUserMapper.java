package com.qingxiang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qingxiang.entity.SysUser;

public interface SysUserMapper extends BaseMapper<SysUser> {

    /** 后台账号列表：按用户名/昵称、角色码、状态筛选，联表取角色名与停用理由。 */
    com.baomidou.mybatisplus.core.metadata.IPage<com.qingxiang.vo.AdminUserVO> selectAdminPage(
            com.baomidou.mybatisplus.core.metadata.IPage<com.qingxiang.vo.AdminUserVO> page,
            @org.apache.ibatis.annotations.Param("keyword") String keyword,
            @org.apache.ibatis.annotations.Param("roleCode") String roleCode,
            @org.apache.ibatis.annotations.Param("status") Integer status);
}
