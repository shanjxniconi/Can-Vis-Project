package com.canvis.service.core.config;

import com.canvis.lib.spring.service.HealthCheckService;
import com.canvis.lib.utility.util.CanvisClusterConfig;
import com.canvis.lib.utility.util.dbc.DbcParser;
import com.canvis.lib.utility.util.json.PlainBigDecimalSerializer;
import com.canvis.lib.utility.util.rs.RegistryProxy;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import com.canvis.lib.utility.util.rs.RegistryProxyIns;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationConfig {

  @Bean
  public CanvisClusterConfig clusterConfig(
      @Value("${canvis.cluster.namespace:cv-loc}") String namespace,
      @Value("${canvis.cluster.service:core}") String service,
      @Value("${canvis.cluster.srv-name:canvis-service-core}") String srvName,
      @Value("${canvis.cluster.srv-port:8080}") Integer srvPort,
      @Value("${canvis.cluster.srv-server:localhost}") String srvServer,
      @Value("${canvis.cluster.ins-name:ins-core}") String insName,
      @Value("${canvis.cluster.rs-mode:none}") String rsMode,
      @Value("${canvis.cluster.reg-server:localhost:5757}") String regServer,
      @Value("${canvis.cluster.cf-server:localhost:5757}") String cfServer) {
    return CanvisClusterConfig.of()
        .namespace(namespace)
        .service(service)
        .srvName(srvName)
        .srvPort(srvPort)
        .srvServer(srvServer)
        .appName(insName)
        .rsMode(rsMode)
        .regServer(regServer)
        .cfServer(cfServer)
        .build();
  }

  @Bean
  public DbcParser dbcParser() {
    return new DbcParser();
  }

  @Bean
  public HealthCheckService healthCheckService() {
    return new HealthCheckService();
  }

  @Bean(destroyMethod = "disconnect")
  public RegistryProxy registryProxy(CanvisClusterConfig clusterConfig) {
    return RegistryProxy.of(clusterConfig);
  }

  @Bean
  public RegistryProxyIns registryProxyIns(RegistryProxy registryProxy) {
    return () -> registryProxy;
  }

  /** Render BigDecimal values as 0.000000001, not 1E-9, in API responses. */
  @Bean
  public Jackson2ObjectMapperBuilderCustomizer plainBigDecimal() {
    SimpleModule module = new SimpleModule().addSerializer(java.math.BigDecimal.class,
        new PlainBigDecimalSerializer());
    return builder -> builder.modulesToInstall(module);
  }
}
