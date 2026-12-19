package com.canvis.reg.monitor;

import com.canvis.lib.spring.service.HealthCheckService;
import com.canvis.lib.utility.util.CanvisClusterConfig;
import com.canvis.lib.utility.util.rs.RegistryProxy;
import com.canvis.lib.utility.util.rs.RegistryProxyIns;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationConfig {

  @Bean
  public CanvisClusterConfig clusterConfig(
      @Value("${canvis.cluster.namespace:cv-loc}") String namespace,
      @Value("${canvis.cluster.service:reg-monitor}") String service,
      @Value("${canvis.cluster.srv-name:canvis-registry-monitor}") String srvName,
      @Value("${canvis.cluster.srv-port:8081}") Integer srvPort,
      @Value("${canvis.cluster.srv-server:localhost}") String srvServer,
      @Value("${canvis.cluster.ins-name:ins-reg-monitor}") String insName,
      @Value("${canvis.cluster.rs-mode:none}") String rsMode,
      @Value("${canvis.cluster.reg-server:localhost:5757}") String regServer,
      @Value("${canvis.cluster.cf-server:localhost:5757}") String cfServer) {
    return CanvisClusterConfig.of()
        .namespace(namespace).service(service).srvName(srvName).srvPort(srvPort).srvServer(srvServer)
        .appName(insName).rsMode(rsMode).regServer(regServer).cfServer(cfServer).build();
  }

  @Bean(destroyMethod = "disconnect")
  public RegistryProxy registryProxy(CanvisClusterConfig clusterConfig) {
    return RegistryProxy.of(clusterConfig);
  }

  @Bean
  public RegistryProxyIns registryProxyIns(RegistryProxy registryProxy) {
    return () -> registryProxy;
  }

  @Bean
  public HealthCheckService healthCheckService() {
    return new HealthCheckService();
  }
}
