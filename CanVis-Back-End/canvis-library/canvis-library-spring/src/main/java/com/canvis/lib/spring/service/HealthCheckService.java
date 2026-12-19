package com.canvis.lib.spring.service;

import com.canvis.lib.utility.dto.HealthCheckDto;
import com.canvis.lib.utility.elum.HealthCheckStatus;
import com.canvis.lib.utility.util.CanvisClusterConfig;
import com.canvis.lib.utility.util.rs.RegistryProxy;
import com.canvis.lib.utility.util.rs.RegistryProxyIns;
import java.util.Optional;

public class HealthCheckService {

  public static final String URI = "/health-check";

  public HealthCheckDto service(String name, String details, HealthCheckStatus status) {
    return new HealthCheckDto(name, details, status);
  }

  public HealthCheckDto rest(String details, HealthCheckStatus status) {
    return new HealthCheckDto("REST-CONTEXT", details, status);
  }

  public HealthCheckDto registryServer(RegistryProxyIns regProxyIns, CanvisClusterConfig clusterConfig) {
    boolean isUp = Optional.ofNullable(regProxyIns.ins()).map(RegistryProxy::isUp).orElse(false);
    HealthCheckStatus status = isUp ? HealthCheckStatus.OK : HealthCheckStatus.NOK;
    return new HealthCheckDto("REGISTRY-SERVER",
        String.format("[%s] %s", clusterConfig.rsMode(), clusterConfig.regServer()), status);
  }
}
