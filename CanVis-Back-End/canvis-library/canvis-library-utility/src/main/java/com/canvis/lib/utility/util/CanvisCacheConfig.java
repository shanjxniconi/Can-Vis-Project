package com.canvis.lib.utility.util;

public record CanvisCacheConfig(String cacheMode, String cacheServer) {

  public static final String MODE_NONE = "none";

  public boolean enabled() {
    return cacheMode != null && !MODE_NONE.equalsIgnoreCase(cacheMode);
  }

  public static Builder of() {
    return new Builder();
  }

  public static class Builder {

    private String cacheMode = MODE_NONE;
    private String cacheServer = "localhost:6379";

    public Builder cacheMode(String cacheMode) {
      this.cacheMode = cacheMode;
      return this;
    }

    public Builder cacheServer(String cacheServer) {
      this.cacheServer = cacheServer;
      return this;
    }

    public CanvisCacheConfig build() {
      return new CanvisCacheConfig(cacheMode, cacheServer);
    }
  }
}
