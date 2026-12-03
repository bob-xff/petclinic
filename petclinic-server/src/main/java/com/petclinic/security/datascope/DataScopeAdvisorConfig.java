package com.petclinic.security.datascope;

import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.Pointcut;
import org.springframework.aop.support.ComposablePointcut;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;

/**
 * 基于 Spring AOP 原生 Advisor 的 @DataScope 切面配置 (零额外 AspectJ 依赖)
 */
@Configuration
public class DataScopeAdvisorConfig {

    @Bean
    public DefaultPointcutAdvisor dataScopePointcutAdvisor() {
        Pointcut methodPointcut = AnnotationMatchingPointcut.forMethodAnnotation(DataScope.class);
        Pointcut classPointcut = AnnotationMatchingPointcut.forClassAnnotation(DataScope.class);
        ComposablePointcut pointcut = new ComposablePointcut(methodPointcut).union(classPointcut);

        MethodInterceptor interceptor = invocation -> {
            DataScope annotation = AnnotatedElementUtils.findMergedAnnotation(invocation.getMethod(), DataScope.class);
            if (annotation == null && invocation.getThis() != null) {
                annotation = AnnotatedElementUtils.findMergedAnnotation(invocation.getThis().getClass(), DataScope.class);
            }
            if (annotation == null) {
                return invocation.proceed();
            }
            DataScopeContext.push(new DataScopeContext.DataScopeRule(
                    annotation.doctorScope(),
                    annotation.doctorColumn(),
                    annotation.ignore()
            ));
            try {
                return invocation.proceed();
            } finally {
                DataScopeContext.pop();
            }
        };

        return new DefaultPointcutAdvisor(pointcut, interceptor);
    }
}
