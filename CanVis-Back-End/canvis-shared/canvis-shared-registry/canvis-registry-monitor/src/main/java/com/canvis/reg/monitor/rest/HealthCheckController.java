package com.canvis.reg.monitor.rest;

import com.canvis.lib.spring.service.HealthCheckService;
import com.canvis.lib.utility.dto.HealthCheckDto;
import com.canvis.lib.utility.elum.HealthCheckStatus;
import com.canvis.lib.utility.util.CanvisClusterConfig;
import com.canvis.lib.utility.util.rs.RegistryProxyIns;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthCheckController {

  private final HealthCheckService healthCheckService;
  private final RegistryProxyIns registryProxyIns;
  private final CanvisClusterConfig clusterConfig;

  public HealthCheckController(HealthCheckService healthCheckService, RegistryProxyIns registryProxyIns,
      CanvisClusterConfig clusterConfig) {
    this.healthCheckService = healthCheckService;
    this.registryProxyIns = registryProxyIns;
    this.clusterConfig = clusterConfig;
  }

  @GetMapping(HealthCheckService.URI)
  public HealthCheckDto[] healthCheck() {
    return new HealthCheckDto[]{
        healthCheckService.rest("reg-monitor", HealthCheckStatus.OK),
        healthCheckService.registryServer(registryProxyIns, clusterConfig)
    };
  }
}
