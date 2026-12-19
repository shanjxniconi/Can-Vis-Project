package com.canvis.reg.monitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;

/**
 * Registry monitor is a read-only view over the registry, it owns no database,
 * so the JPA/DataSource auto configuration inherited from canvis-library-spring
 * is excluded.
 */
@SpringBootApplication(
    scanBasePackages = "com.canvis.reg.monitor",
    exclude = {DataSourceAutoConfiguration.class, HibernateJpaAutoConfiguration.class})
public class ApplicationContext {

  public static void main(String[] args) {
    SpringApplication.run(ApplicationContext.class, args);
  }
}
