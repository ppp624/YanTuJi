package com.yantuji;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.yantuji")
public class YantujiApplication {

    public static void main(String[] args) {
        SpringApplication.run(YantujiApplication.class, args);
    }
}
