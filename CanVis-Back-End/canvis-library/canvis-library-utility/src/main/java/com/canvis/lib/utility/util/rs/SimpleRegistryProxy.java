package com.canvis.lib.utility.util.rs;

import com.canvis.lib.utility.util.CanvisClusterConfig;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Simple registry proxy: one socket, 5s ping, conf subscription only.
 * Task/event/EDI routing from GStar is intentionally not ported.
 */
public class SimpleRegistryProxy implements RegistryProxy {

  private static final Logger logger = LoggerFactory.getLogger(SimpleRegistryProxy.class);

  private final CanvisClusterConfig config;
  private final String host;
  private final int port;

  private final Map<String, List<MsgConsumer<String>>> consumers = new ConcurrentHashMap<>();
  private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2, r -> {
    Thread t = new Thread(r, "canvis-registry-proxy");
    t.setDaemon(true);
    return t;
  });

  private volatile SimpleRegistryClient client;
  private volatile boolean stopped = true;

  public SimpleRegistryProxy(CanvisClusterConfig config) {
    this.config = config;
    String server = StringUtils.defaultIfBlank(config.regServer(), "localhost:5757");
    this.host = StringUtils.substringBefore(server, ":");
    this.port = Integer.parseInt(StringUtils.defaultIfBlank(StringUtils.substringAfter(server, ":"), "5757"));
  }

  @Override
  public synchronized void connect() {
    if (!stopped) {
      return;
    }
    stopped = false;
    client = new SimpleRegistryClient(config, host, port);
    client.setMsgListener(this::dispatch);
    try {
      client.up();
    } catch (RuntimeException e) {
      logger.warn("Registry unavailable at {}:{}, will retry every 10s.", host, port);
    }
    scheduler.scheduleAtFixedRate(this::ping, 5, 5, TimeUnit.SECONDS);
    scheduler.scheduleAtFixedRate(this::ensureConnected, 10, 10, TimeUnit.SECONDS);
  }

  private void ping() {
    SimpleRegistryClient c = client;
    if (c != null && c.isUp()) {
      c.sendMsgToServer("ping");
    }
  }

  private void ensureConnected() {
    if (stopped) {
      return;
    }
    SimpleRegistryClient c = client;
    if (c == null || !c.isUp()) {
      try {
        c = new SimpleRegistryClient(config, host, port);
        c.setMsgListener(this::dispatch);
        c.up();
        client = c;
        logger.info("Registry reconnected to {}:{}.", host, port);
      } catch (RuntimeException e) {
        logger.debug("Registry reconnect failed: {}", e.getMessage());
      }
    }
  }

  private void dispatch(String msg) {
    consumers.forEach((regex, list) -> {
      if (Pattern.matches(regex, msg)) {
        list.forEach(c -> {
          try {
            c.process(msg);
          } catch (Exception e) {
            logger.error("Registry message consumer failed for [{}]", msg, e);
          }
        });
      }
    });
  }

  @Override
  public void disconnect() {
    stopped = true;
    scheduler.shutdownNow();
    if (client != null) {
      client.down();
    }
  }

  @Override
  public boolean isUp() {
    SimpleRegistryClient c = client;
    return c != null && c.isUp();
  }

  @Override
  public void push(String cmd, String msg) {
    SimpleRegistryClient c = client;
    if (c != null && c.isUp()) {
      c.sendMsgToServer(cmd + "=" + StringUtils.defaultString(msg));
    }
  }

  @Override
  public void subscribe(String topic) {
    push("sub", topic);
  }

  @Override
  public void unsubscribe(String topic) {
    push("unsub", topic);
  }

  @Override
  public void addMsgConsumer(String[] patterns, MsgConsumer<String> consumer) {
    for (String pattern : patterns) {
      consumers.computeIfAbsent(pattern, k -> new CopyOnWriteArrayList<>()).add(consumer);
    }
  }
}
