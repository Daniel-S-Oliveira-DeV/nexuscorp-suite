package br.com.nexuscorp.server;

import br.com.nexuscorp.server.config.SecurityProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAspectJAutoProxy
@EnableConfigurationProperties(SecurityProperties.class)
public class NexusCorpServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(NexusCorpServerApplication.class, args);
    }
}