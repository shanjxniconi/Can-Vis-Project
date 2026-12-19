package com.canvis.lib.utility.util.rs;

import com.canvis.lib.utility.util.CanvisClusterConfig;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Line oriented registry client. Every frame is base64 encoded text, matching
 * {@code canvis-registry-server} ({@code Console}/{@code Channel}).
 */
public class SimpleRegistryClient extends Thread {

  private static final Logger logger = LoggerFactory.getLogger(SimpleRegistryClient.class);

  public static final long PING_INTERVAL_MS = 5_000L;
  public static final long ALIVE_WINDOW_MS = 60_000L;

  private final CanvisClusterConfig config;
  private final String host;
  private final int port;

  private volatile Socket socket;
  private volatile PrintWriter writer;
  private volatile BufferedReader reader;
  private volatile boolean running;
  private volatile long lastPingTs = System.currentTimeMillis();

  private Consumer<String> msgListener = msg -> { };

  public SimpleRegistryClient(CanvisClusterConfig config, String host, int port) {
    super("canvis-registry-client");
    setDaemon(true);
    this.config = config;
    this.host = host;
    this.port = port;
  }

  public void setMsgListener(Consumer<String> listener) {
    this.msgListener = listener == null ? msg -> { } : listener;
  }

  public synchronized void up() {
    if (running) {
      return;
    }
    try {
      socket = new Socket();
      socket.connect(new InetSocketAddress(host, port), 5_000);
      socket.setKeepAlive(true);
      reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
      writer = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
      running = true;
      lastPingTs = System.currentTimeMillis();
      sendRaw(registerMessage());
      logger.info("Registry client connected to {}:{}.", host, port);
      start();
    } catch (IOException e) {
      running = false;
      closeQuietly();
      throw new IllegalStateException("Failed to connect registry " + host + ":" + port, e);
    }
  }

  private String registerMessage() {
    return "register=" + String.join("|",
        config.namespace(), config.srvName(), "http", config.serviceUrl(), config.appName());
  }

  @Override
  public void run() {
    while (running) {
      try {
        String line = reader.readLine();
        if (line == null) {
          break;
        }
        String msg = new String(Base64.getDecoder().decode(line), StandardCharsets.UTF_8);
        if ("ping".equals(msg)) {
          lastPingTs = System.currentTimeMillis();
        } else {
          msgListener.accept(msg);
        }
      } catch (Exception e) {
        if (running) {
          logger.warn("Registry connection lost: {}", e.getMessage());
        }
        break;
      }
    }
    running = false;
    closeQuietly();
  }

  public synchronized void sendMsgToServer(String message) {
    if (writer == null) {
      return;
    }
    sendRaw(message);
  }

  private void sendRaw(String message) {
    String frame = Base64.getEncoder().encodeToString(message.getBytes(StandardCharsets.UTF_8));
    writer.println(frame);
    writer.flush();
  }

  public boolean isUp() {
    return running && socket != null && socket.isConnected() && !socket.isClosed()
        && (System.currentTimeMillis() - lastPingTs) < ALIVE_WINDOW_MS;
  }

  public synchronized void down() {
    running = false;
    try {
      if (writer != null) {
        writer.println(Base64.getEncoder().encodeToString("exit=".getBytes(StandardCharsets.UTF_8)));
        writer.flush();
      }
    } catch (Exception ignored) {
      // best effort
    }
    closeQuietly();
  }

  private void closeQuietly() {
    try {
      if (socket != null) {
        socket.close();
      }
    } catch (IOException ignored) {
      // best effort
    }
    socket = null;
    writer = null;
    reader = null;
  }

  public synchronized void reset() {
    down();
    up();
  }
}
