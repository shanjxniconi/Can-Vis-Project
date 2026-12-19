package com.canvis.service.core.dto.dbcImport;

import java.util.Date;

/**
 * Result of one uploaded file. When duplicate is true the hash already existed
 * for the brand, messageCount is 0 and the stored rules were not touched.
 */
public record DbcImportResponse(
    String brand,
    String fileName,
    String importUuid,
    String fileHash,
    int ruleCount,
    int messageCount,
    boolean duplicate,
    Date importedAt) {

  public static Builder of() {
    return new Builder();
  }

  public static class Builder {

    private String brand;
    private String fileName;
    private String importUuid;
    private String fileHash;
    private int ruleCount;
    private int messageCount;
    private boolean duplicate;
    private Date importedAt;

    public Builder brand(String brand) {
      this.brand = brand;
      return this;
    }

    public Builder fileName(String fileName) {
      this.fileName = fileName;
      return this;
    }

    public Builder importUuid(String importUuid) {
      this.importUuid = importUuid;
      return this;
    }

    public Builder fileHash(String fileHash) {
      this.fileHash = fileHash;
      return this;
    }

    public Builder ruleCount(int ruleCount) {
      this.ruleCount = ruleCount;
      return this;
    }

    public Builder messageCount(int messageCount) {
      this.messageCount = messageCount;
      return this;
    }

    public Builder duplicate(boolean duplicate) {
      this.duplicate = duplicate;
      return this;
    }

    public Builder importedAt(Date importedAt) {
      this.importedAt = importedAt;
      return this;
    }

    public DbcImportResponse build() {
      return new DbcImportResponse(brand, fileName, importUuid, fileHash, ruleCount, messageCount,
          duplicate, importedAt);
    }
  }
}
