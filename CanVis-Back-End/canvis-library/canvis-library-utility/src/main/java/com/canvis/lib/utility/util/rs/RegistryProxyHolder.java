package com.canvis.lib.utility.util.rs;

final class RegistryProxyHolder {

  private static volatile RegistryProxy instance;

  private RegistryProxyHolder() {
  }

  static RegistryProxy get() {
    return instance;
  }

  static void set(RegistryProxy proxy) {
    instance = proxy;
  }

  static void clear() {
    instance = null;
  }
}
