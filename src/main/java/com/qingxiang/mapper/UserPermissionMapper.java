package com.qingxiang.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qingxiang.entity.UserPermission;
import org.apache.ibatis.annotations.Param;

/**
 * 账号权限表：鉴权读取、授予、撤销。
 */
public interface UserPermissionMapper extends BaseMapper<UserPermission> {

    /** 该账号当前持有的权限码，按码排序，便于稳定输出。 */
    java.util.List<String> selectCodes(@Param("userId") Long userId);

    /** 同一权限码当前有多少账号持有（含已停用账号），用于「最后一个管理者」保护。 */
    int countHolders(@Param("code") String code);

    /** 批量取多个账号的权限，后台列表用，避免逐行查询。 */
    java.util.List<com.qingxiang.entity.UserPermission> selectByUserIds(@Param("userIds") java.util.List<Long> userIds);
}
