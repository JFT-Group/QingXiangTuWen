package com.qingxiang.aspect.permission;

import com.qingxiang.dto.LoginUser;
import com.qingxiang.exception.BusinessException;
import com.qingxiang.util.CurrentUser;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

/**
 * Controller 权限切面：拦截器管“有没有登录”，本切面管“有没有权限码”。
 *
 * <p>必须由 SpringMvcConfig 以 @Bean 注册在子容器；放父容器会静默失效。
 * 资源归属（作者只能改自己的内容）仍在 Service 复核。</p>
 */
@Aspect
public class PermissionAspect {

    /**
     * 切点用 {@code @annotation(permission)}：命中的注解实例按参数名直接绑进来，
     * 不必再 {@code joinPoint.getSignature()} 反射取一遍。
     */
    @Around("@annotation(permission)")
    public Object check(ProceedingJoinPoint joinPoint, RequirePermission permission) throws Throwable {
        LoginUser user = CurrentUser.get(); // 获取当前用户
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }

        if (!user.hasPermission(permission.value())) {
            throw new BusinessException(403, "无权限执行该操作");
        }
        return joinPoint.proceed();
    }
}
