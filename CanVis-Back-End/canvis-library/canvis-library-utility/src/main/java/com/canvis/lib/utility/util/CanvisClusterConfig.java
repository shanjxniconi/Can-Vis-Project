package com.canvis.lib.utility.util;

import org.apache.commons.lang3.StringUtils;

/**
 * Cluster coordinates of the running service. Values come from
 * {@code canvis.cluster.*} and are used for both registry registration and
 * Kubernetes style service discovery.
 */
public record CanvisClusterConfig(
    String namespace,
    String service,
    String srvName,
    Integer srvPort,
    String srvServer,
    String appName,
    String rsMode,
    String regServer,
    String cfServer) {

  public static final String RS_MODE_NONE = "none";
  public static final String RS_MODE_SIMPLE = "simple";

  public boolean registryEnabled() {
    return !StringUtils.equalsIgnoreCase(RS_MODE_NONE, rsMode);
  }

  /** URL other services should use to reach this instance. */
  public String serviceUrl() {
    String server = StringUtils.isNotBlank(srvServer)
        ? srvServer
        : String.format("%s.%s.svc.cluster.local", srvName, namespace);
    return String.format("http://%s:%d", server, srvPort);
  }

  public static Builder of() {
    return new Builder();
  }

  public static class Builder {

    private String namespace = "cv-loc";
    private String service = "core";
    private String srvName = "canvis-service-core";
    private Integer srvPort = 8080;
    private String srvServer = "localhost";
    private String appName = "ins-core";
    private String rsMode = RS_MODE_NONE;
    private String regServer = "localhost:5757";
    private String cfServer = "localhost:5757";

    public Builder namespace(String namespace) {
      this.namespace = namespace;
      return this;
    }

    public Builder service(String service) {
      this.service = service;
      return this;
    }

    public Builder srvName(String srvName) {
      this.srvName = srvName;
      return this;
    }

    public Builder srvPort(Integer srvPort) {
      this.srvPort = srvPort;
      return this;
    }

    public Builder srvServer(String srvServer) {
      this.srvServer = srvServer;
      return this;
    }

    public Builder appName(String appName) {
      this.appName = appName;
      return this;
    }

    public Builder rsMode(String rsMode) {
      this.rsMode = rsMode;
      return this;
    }

    public Builder regServer(String regServer) {
      this.regServer = regServer;
      return this;
    }

    public Builder cfServer(String cfServer) {
      this.cfServer = cfServer;
      return this;
    }

    public CanvisClusterConfig build() {
      return new CanvisClusterConfig(namespace, service, srvName, srvPort, srvServer, appName, rsMode, regServer,
          cfServer);
    }
  }
}
