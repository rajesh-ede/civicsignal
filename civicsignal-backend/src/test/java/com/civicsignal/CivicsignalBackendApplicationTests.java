package com.civicsignal;

import com.civicsignal.storage.StorageProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@EnableConfigurationProperties(StorageProperties.class)
class CivicsignalBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
