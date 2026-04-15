package com.ice.cute_game;

import org.dromara.x.file.storage.spring.EnableFileStorage;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableFileStorage
@EnableScheduling
@SpringBootApplication
public class CuteGameApplication {

    static {
        System.setProperty("java.net.preferIPv4Stack", "true");
    }

    public static void main(String[] args) {
        SpringApplication.run(CuteGameApplication.class, args);
    }

}
