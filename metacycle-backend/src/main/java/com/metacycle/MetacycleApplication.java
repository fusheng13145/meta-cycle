package com.metacycle;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
@MapperScan("com.metacycle.**.mapper")
public class MetacycleApplication {

    public static void main(String[] args) {
        SpringApplication.run(MetacycleApplication.class, args);
    }
}
