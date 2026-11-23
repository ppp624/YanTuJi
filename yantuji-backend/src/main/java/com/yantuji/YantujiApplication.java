package com.yantuji;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class YantujiApplication {

    public static void main(String[] args) {
        SpringApplication.run(YantujiApplication.class, args);
    }
}
