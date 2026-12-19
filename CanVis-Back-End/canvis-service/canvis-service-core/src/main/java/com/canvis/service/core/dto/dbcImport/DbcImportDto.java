package com.canvis.service.core.dto.dbcImport;

import java.util.Date;

/** Business-layer view of one CV_DBC_IMPORT row. */
public record DbcImportDto(
    Long id,
    String uuid,
    String brand,
    String fileName,
    String fileHash,
    Integer ruleCount,
    Date importedAt) {

  public static Builder of() {
    return new Builder();
  }

  public static class Builder {

    private Long id;
    private String uuid;
    private String brand;
    private String fileName;
    private String fileHash;
    private Integer ruleCount;
    private Date importedAt;

    public Builder id(Long id) {
      this.id = id;
      return this;
    }

    public Builder uuid(String uuid) {
      this.uuid = uuid;
      return this;
    }

    public Builder brand(String brand) {
      this.brand = brand;
      return this;
    }

    public Builder fileName(String fileName) {
      this.fileName = fileName;
      return this;
    }

    public Builder fileHash(String fileHash) {
      this.fileHash = fileHash;
      return this;
    }

    public Builder ruleCount(Integer ruleCount) {
      this.ruleCount = ruleCount;
      return this;
    }

    public Builder importedAt(Date importedAt) {
      this.importedAt = importedAt;
      return this;
    }

    public DbcImportDto build() {
      return new DbcImportDto(id, uuid, brand, fileName, fileHash, ruleCount, importedAt);
    }
  }
}
