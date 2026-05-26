package com.booknext.book.config;

import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class AppConfigTest {

    @Autowired
    private AppConfig appConfig;

    @Autowired
    private ApplicationContext context;

    @Test
    void testAppConfig() {
        assertNotNull(appConfig.modelMapper());
        ModelMapper mapper = context.getBean(ModelMapper.class);
        assertNotNull(mapper);
    }
}
