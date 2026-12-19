package com.canvis.lib.utility.util.rs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Used when {@code canvis.cluster.rs-mode=none}: a single instance does not
 * need service discovery, but the application code keeps the same dependency.
 */
final class NoopRegistryProxy implements RegistryProxy {

  static final NoopRegistryProxy INSTANCE = new NoopRegistryProxy();

  private static final Logger logger = LoggerFactory.getLogger(NoopRegistryProxy.class);

  private NoopRegistryProxy() {
  }

  @Override
  public void connect() {
    logger.info("Registry proxy disabled (rs-mode=none).");
  }

  @Override
  public void disconnect() {
  }

  @Override
  public boolean isUp() {
    return true;
  }

  @Override
  public void push(String cmd, String msg) {
    logger.debug("Dropped registry message [{}={}] (rs-mode=none).", cmd, msg);
  }

  @Override
  public void subscribe(String topic) {
  }

  @Override
  public void unsubscribe(String topic) {
  }

  @Override
  public void addMsgConsumer(String[] patterns, MsgConsumer<String> consumer) {
  }
}
