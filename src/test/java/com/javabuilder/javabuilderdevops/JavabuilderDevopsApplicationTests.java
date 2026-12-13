package com.javabuilder.javabuilderdevops;

import com.javabuilder.javabuilderdevops.repository.RedisTokenRepository;
import com.javabuilder.javabuilderdevops.service.MailService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class JavabuilderDevopsApplicationTests {

    @MockitoBean
    private RedisTokenRepository redisTokenRepository;

    @MockitoBean
    private MailService mailService;

    @Test
    void contextLoads() {
    }
}
