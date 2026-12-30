package com.civicsignal;

import com.civicsignal.storage.StorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(StorageProperties.class)
public class CivicsignalBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(CivicsignalBackendApplication.class, args);
    }
}
