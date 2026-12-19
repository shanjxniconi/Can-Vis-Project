package com.canvis.reg.monitor.rest;

import com.canvis.lib.spring.service.HealthCheckService;
import com.canvis.lib.utility.dto.HealthCheckDto;
import com.canvis.lib.utility.elum.HealthCheckStatus;
import com.canvis.lib.utility.util.CanvisClusterConfig;
import com.canvis.lib.utility.util.rs.RegistryProxyIns;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/registry")
public class RegistryMonitorController {

  private final HealthCheckService healthCheckService;
  private final RegistryProxyIns registryProxyIns;
  private final CanvisClusterConfig clusterConfig;

  public RegistryMonitorController(HealthCheckService healthCheckService, RegistryProxyIns registryProxyIns,
      CanvisClusterConfig clusterConfig) {
    this.healthCheckService = healthCheckService;
    this.registryProxyIns = registryProxyIns;
    this.clusterConfig = clusterConfig;
  }

  @GetMapping("/info")
  public CanvisClusterConfig info() {
    return clusterConfig;
  }

  @GetMapping("/health-check")
  public HealthCheckDto healthCheck() {
    return healthCheckService.registryServer(registryProxyIns, clusterConfig);
  }

  @GetMapping("/status")
  public HealthCheckDto status() {
    boolean up = registryProxyIns.ins().isUp();
    return healthCheckService.service("REGISTRY-CLIENT",
        "[" + clusterConfig.rsMode() + "] " + clusterConfig.regServer(),
        up ? HealthCheckStatus.OK : HealthCheckStatus.NOK);
  }
}
