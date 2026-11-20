package com.petclinic;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 宠物门诊全流程平台启动类
 */
@SpringBootApplication(exclude = {
    org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration.class,
    org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration.class
})
@EnableScheduling
@MapperScan("com.petclinic.mapper")
public class PetClinicApplication {

    public static void main(String[] args) {
        SpringApplication.run(PetClinicApplication.class, args);
        System.out.println("=================================================");
        System.out.println(" 宠物门诊全流程平台 (PetClinic Server) 启动成功! ");
        System.out.println(" 接口文档/服务地址: http://localhost:8080/api/v1 ");
        System.out.println(" WebSocket 端点: ws://localhost:8080/ws/queue    ");
        System.out.println("=================================================");
    }
}
