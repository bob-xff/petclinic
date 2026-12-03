package com.petclinic.security.datascope;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 声明式数据权限范围注解：配合 MyBatis-Plus DataPermissionInterceptor 将权限校验下沉至 SQL 拦截层
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DataScope {

    /**
     * 当当前角色为 DOCTOR 时，是否自动按 doctor_id 隔离接诊/病历数据
     */
    boolean doctorScope() default false;

    /**
     * 医生归属列名 (默认为 doctor_id)
     */
    String doctorColumn() default "doctor_id";

    /**
     * 是否显式跳过当前方法内的数据权限 SQL 过滤 (适用于公共脱敏聚合统计，如候诊大屏)
     */
    boolean ignore() default false;
}
