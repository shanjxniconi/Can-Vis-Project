package com.canvis.service.core.service.dbcImport;

import com.canvis.service.core.dao.dbcImport.DbcImportDaoImpl;
import com.canvis.service.core.dto.dbcImport.DbcImportResponse;
import com.canvis.service.core.entity.dbcImport.DbcImportEntity;
import com.canvis.service.core.entity.dbcRule.DbcRuleEntity;
import com.canvis.service.core.service.dbcRule.DbcRuleSyncService;
import com.canvis.service.core.service.dbcRule.DbcRuleValidator;
import com.canvis.lib.utility.dto.dbc.DbcMessage;
import com.canvis.lib.utility.dto.dbc.DbcSignal;
import com.canvis.lib.utility.dto.dbc.DbcValue;
import com.canvis.lib.utility.util.JsonUtil;
import com.canvis.lib.utility.util.dbc.DbcParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * DBC upload pipeline: brand + hash -> dedupe -> parse -> diff-sync rules per
 * CAN module for that brand. Only metadata is kept in CV_DBC_IMPORT; uploaded
 * bytes are never persisted.
 */
@Service
public class DbcImportService {

  /** Upload limit agreed with the product: 20MB per file. */
  public static final long MAX_FILE_SIZE = 20L * 1024 * 1024;

  private final DbcParser parser;
  private final DbcImportDaoImpl importDao;
  private final DbcRuleSyncService ruleSyncService;

  public DbcImportService(DbcParser parser, DbcImportDaoImpl importDao,
                          DbcRuleSyncService ruleSyncService) {
    this.parser = parser;
    this.importDao = importDao;
    this.ruleSyncService = ruleSyncService;
  }

  public DbcImportResponse importDbc(String brand, MultipartFile file) {
    return importDbc(brand, file, false);
  }

  /**
   * @param overwriteManual when true, manual rules with the same rule identity
   *        are updated in place; when false (default) they are left untouched
   *        and reported as skipped/manual conflicts.
   */
  @Transactional
  public DbcImportResponse importDbc(String brand, MultipartFile file, boolean overwriteManual) {
    String scopedBrand = DbcRuleValidator.requireBrand(brand);
    if (file == null) {
      throw new IllegalArgumentException("DBC file is required");
    }
    return importOne(scopedBrand, file, overwriteManual);
  }

  private DbcImportResponse importOne(String brand, MultipartFile file, boolean overwriteManual) {
    byte[] bytes = read(file);
    String fileName = file.getOriginalFilename() == null ? "upload.dbc" : file.getOriginalFilename();
    String lowerName = fileName.toLowerCase();
    if (!lowerName.endsWith(".dbc") && !lowerName.endsWith(".txt")) {
      throw new IllegalArgumentException("Only .dbc or .txt files are accepted");
    }
    String hash = DigestUtils.sha256Hex(bytes);

    Optional<DbcImportEntity> existing = importDao.findByBrandAndFileHash(brand, hash);
    if (existing.isPresent()) {
      DbcImportEntity imported = existing.get();
      return response(imported, 0, true, 0, 0, 0, 0, 0, 0);
    }

    List<DbcMessage> messages = parser.parse(new String(bytes, StandardCharsets.UTF_8));
    Set<Integer> seenCanIds = new HashSet<>();
    for (DbcMessage message : messages) {
      if (!seenCanIds.add(message.canId())) {
        throw new IllegalArgumentException("Duplicate CAN ID in DBC file: " + message.canId());
      }
    }

    DbcImportEntity imported = new DbcImportEntity();
    imported.setCommonProperties();
    imported.setBrand(brand);
    imported.setFileName(fileName);
    imported.setFileHash(hash);
    imported.setImportedAt(new Date());
    imported.setRuleCount(0);
    importDao.save(imported);

    int ruleCount = 0;
    int added = 0;
    int updated = 0;
    int deleted = 0;
    int skippedManual = 0;
    int preservedManual = 0;
    int overwrittenManual = 0;
    for (DbcMessage message : messages) {
      List<DbcRuleEntity> rules = toRules(brand, message, imported.getUuid());
      DbcRuleSyncService.SyncResult result =
          ruleSyncService.syncModule(brand, message.canId(), rules, overwriteManual);
      ruleCount += rules.size();
      added += result.added();
      updated += result.updated();
      deleted += result.deleted();
      skippedManual += result.skippedManual();
      preservedManual += result.preservedManual();
      overwrittenManual += result.overwrittenManual();
    }
    imported.setRuleCount(ruleCount);
    importDao.save(imported);
    return response(imported, messages.size(), false, added, updated, deleted, skippedManual,
        preservedManual, overwrittenManual);
  }

  private DbcImportResponse response(DbcImportEntity imported, int messageCount, boolean duplicate,
                                     int added, int updated, int deleted, int skippedManual,
                                     int preservedManual, int overwrittenManual) {
    return DbcImportResponse.of()
        .brand(imported.getBrand())
        .fileName(imported.getFileName())
        .importUuid(imported.getUuid())
        .fileHash(imported.getFileHash())
        .ruleCount(imported.getRuleCount() == null ? 0 : imported.getRuleCount())
        .messageCount(messageCount)
        .duplicate(duplicate)
        .importedAt(imported.getImportedAt())
        .added(added)
        .updated(updated)
        .deleted(deleted)
        .skippedManual(skippedManual)
        .preservedManual(preservedManual)
        .overwrittenManual(overwrittenManual)
        .build();
  }

  private List<DbcRuleEntity> toRules(String brand, DbcMessage message, String importUuid) {
    List<DbcRuleEntity> rules = new ArrayList<>(message.signals().size());
    for (DbcSignal signal : message.signals()) {
      DbcRuleEntity rule = new DbcRuleEntity();
      rule.setCommonProperties();
      rule.setBrand(brand);
      rule.setImportUuid(importUuid);
      rule.setMsgName(message.name());
      rule.setTransmitterName(message.transmitter());
      rule.setMsgDlc(message.dlc());
      rule.setCanId(message.canId());
      rule.setRuleName(signal.name());
      rule.setStartBit(signal.startBit());
      rule.setBitLength(signal.bitLength());
      rule.setByteOrder(signal.byteOrder());
      rule.setSigned(signal.signed());
      rule.setFactor(signal.factor());
      rule.setOffsetValue(signal.offset());
      rule.setMinValue(signal.min());
      rule.setMaxValue(signal.max());
      rule.setRuleUnit(signal.unit());
      rule.setReceivers(signal.receivers());
      rule.setRuleFormula(signal.formula());
      rule.setValTxt(valJson(signal.values()));
      rules.add(rule);
    }
    return rules;
  }

  /** Serialize the signal's VAL_ entries; a signal without VAL_ leaves VAL_TXT null. */
  private static String valJson(List<DbcValue> values) {
    return values == null || values.isEmpty() ? null : JsonUtil.render(values);
  }

  private byte[] read(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new IllegalArgumentException("DBC file is required");
    }
    if (file.getSize() > MAX_FILE_SIZE) {
      throw new IllegalArgumentException("DBC file exceeds the 20MB upload limit");
    }
    try {
      return file.getBytes();
    } catch (IOException e) {
      throw new IllegalStateException("Failed to read the uploaded DBC file", e);
    }
  }
}
