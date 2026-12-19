package com.canvis.lib.utility.util.rs;

import com.canvis.lib.utility.util.CanvisClusterConfig;

/**
 * Runtime view of the 5757 registry. Only configuration style messages are
 * supported: {@code register}, {@code sub}/{@code unsub}, {@code conf} and
 * {@code ping}. There is no task/event/EDI channel in CanVis.
 */
public interface RegistryProxy {

  void connect();

  void disconnect();

  boolean isUp();

  void push(String cmd, String msg);

  void subscribe(String topic);

  void unsubscribe(String topic);

  void addMsgConsumer(String[] patterns, MsgConsumer<String> consumer);

  /** Create and connect the proxy described by the cluster configuration. */
  static RegistryProxy of(CanvisClusterConfig config) {
    RegistryProxy proxy = config.registryEnabled() ? new SimpleRegistryProxy(config) : NoopRegistryProxy.INSTANCE;
    RegistryProxyHolder.set(proxy);
    proxy.connect();
    return proxy;
  }

  /**
   * Look up the already created proxy. {@code none} mode (or a proxy that has
   * not been started yet) yields a no-op implementation so callers never need
   * null checks.
   */
  static RegistryProxy ins(String rsMode) {
    RegistryProxy proxy = RegistryProxyHolder.get();
    return proxy != null ? proxy : NoopRegistryProxy.INSTANCE;
  }

  static void reset() {
    RegistryProxy proxy = RegistryProxyHolder.get();
    if (proxy != null) {
      proxy.disconnect();
    }
    RegistryProxyHolder.clear();
  }
}
