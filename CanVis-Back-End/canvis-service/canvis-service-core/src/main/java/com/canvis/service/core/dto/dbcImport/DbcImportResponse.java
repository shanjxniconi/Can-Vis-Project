package com.canvis.service.core.dto.dbcImport;

import java.util.Date;

/**
 * Result of one uploaded file. When duplicate is true the hash already existed
 * for the brand, messageCount is 0 and the stored rules were not touched.
 * Import is a diff sync per CAN module: added/updated/deleted describe imported
 * rows, while skippedManual/preservedManual/overwrittenManual describe the
 * handling of manual rules (import_uuid is null).
 */
public record DbcImportResponse(
    String brand,
    String fileName,
    String importUuid,
    String fileHash,
    int ruleCount,
    int messageCount,
    boolean duplicate,
    Date importedAt,
    int added,
    int updated,
    int deleted,
    int skippedManual,
    int preservedManual,
    int overwrittenManual) {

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
    private int added;
    private int updated;
    private int deleted;
    private int skippedManual;
    private int preservedManual;
    private int overwrittenManual;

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

    public Builder added(int added) {
      this.added = added;
      return this;
    }

    public Builder updated(int updated) {
      this.updated = updated;
      return this;
    }

    public Builder deleted(int deleted) {
      this.deleted = deleted;
      return this;
    }

    public Builder skippedManual(int skippedManual) {
      this.skippedManual = skippedManual;
      return this;
    }

    public Builder preservedManual(int preservedManual) {
      this.preservedManual = preservedManual;
      return this;
    }

    public Builder overwrittenManual(int overwrittenManual) {
      this.overwrittenManual = overwrittenManual;
      return this;
    }

    public DbcImportResponse build() {
      return new DbcImportResponse(brand, fileName, importUuid, fileHash, ruleCount, messageCount,
          duplicate, importedAt, added, updated, deleted, skippedManual, preservedManual,
          overwrittenManual);
    }
  }
}
