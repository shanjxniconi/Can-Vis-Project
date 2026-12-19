package com.canvis.service.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.canvis.service.core"})
@EntityScan(basePackages = {"com.canvis.lib.utility.entity", "com.canvis.service.core"})
@EnableJpaRepositories(basePackages = "com.canvis.service.core")
public class ApplicationContext {

  public static void main(String[] args) {
    SpringApplication.run(ApplicationContext.class, args);
  }
}
