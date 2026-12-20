package com.canvis.service.core.entity.dbcImport;

import com.canvis.lib.utility.entity.BaseEntity;
import java.util.Date;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

/**
 * One DBC file import. Keeps only metadata: the rules themselves live in
 * CV_DBC_RULE and can be traced back through IMPORT_UUID.
 */
@Entity
@Table(name = "CV_DBC_IMPORT")
public class DbcImportEntity extends BaseEntity {

  @Column(name = "BRAND", nullable = false, length = 64)
  private String brand;

  @Column(name = "FILE_NAME", nullable = false, length = 255)
  private String fileName;

  @Column(name = "FILE_HASH", nullable = false, length = 64)
  private String fileHash;

  @Column(name = "RULE_COUNT", nullable = false)
  private Integer ruleCount = 0;

  @Column(name = "IMPORTED_AT", nullable = false)
  @Temporal(TemporalType.TIMESTAMP)
  private Date importedAt = new Date();

  public String getBrand() {
    return brand;
  }

  public void setBrand(String brand) {
    this.brand = brand;
  }

  public String getFileName() {
    return fileName;
  }

  public void setFileName(String fileName) {
    this.fileName = fileName;
  }

  public String getFileHash() {
    return fileHash;
  }

  public void setFileHash(String fileHash) {
    this.fileHash = fileHash;
  }

  public Integer getRuleCount() {
    return ruleCount;
  }

  public void setRuleCount(Integer ruleCount) {
    this.ruleCount = ruleCount;
  }

  public Date getImportedAt() {
    return importedAt;
  }

  public void setImportedAt(Date importedAt) {
    this.importedAt = importedAt;
  }
}
