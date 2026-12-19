package com.canvis.service.core.service.dbcImport;

import com.canvis.service.core.dao.dbcImport.DbcImportDaoImpl;
import com.canvis.service.core.dao.dbcRule.DbcRuleDaoImpl;
import com.canvis.service.core.dto.dbcImport.DbcImportResponse;
import com.canvis.service.core.entity.dbcImport.DbcImport;
import com.canvis.service.core.entity.dbcRule.DbcRule;
import com.canvis.lib.utility.dto.dbc.DbcMessage;
import com.canvis.lib.utility.dto.dbc.DbcSignal;
import com.canvis.lib.utility.util.dbc.DbcParser;
import com.canvis.service.core.service.dbcRule.DbcRuleValidator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * DBC upload pipeline: brand + hash -> dedupe -> parse -> replace rules module
 * by module for that brand. Only metadata is kept in CV_DBC_IMPORT; uploaded
 * bytes are never persisted.
 */
@Service
public class DbcImportService {

  /** Upload limit agreed with the product: 20MB per file. */
  public static final long MAX_FILE_SIZE = 20L * 1024 * 1024;

  private final DbcParser parser;
  private final DbcImportDaoImpl importDao;
  private final DbcRuleDaoImpl ruleDao;

  public DbcImportService(DbcParser parser, DbcImportDaoImpl importDao, DbcRuleDaoImpl ruleDao) {
    this.parser = parser;
    this.importDao = importDao;
    this.ruleDao = ruleDao;
  }

  @Transactional
  public DbcImportResponse importDbc(String brand, MultipartFile file) {
    String scopedBrand = DbcRuleValidator.requireBrand(brand);
    if (file == null) {
      throw new IllegalArgumentException("DBC file is required");
    }
    return importOne(scopedBrand, file);
  }

  private DbcImportResponse importOne(String brand, MultipartFile file) {
    byte[] bytes = read(file);
    String fileName = file.getOriginalFilename() == null ? "upload.dbc" : file.getOriginalFilename();
    String lowerName = fileName.toLowerCase();
    if (!lowerName.endsWith(".dbc") && !lowerName.endsWith(".txt")) {
      throw new IllegalArgumentException("Only .dbc or .txt files are accepted");
    }
    String hash = DigestUtils.sha256Hex(bytes);

    Optional<DbcImport> existing = importDao.findByBrandAndFileHash(brand, hash);
    if (existing.isPresent()) {
      DbcImport imported = existing.get();
      return response(imported, 0, true);
    }

    List<DbcMessage> messages = parser.parse(new String(bytes, StandardCharsets.UTF_8));
    DbcImport imported = new DbcImport();
    imported.setCommonProperties();
    imported.setBrand(brand);
    imported.setFileName(fileName);
    imported.setFileHash(hash);
    imported.setImportedAt(new Date());
    imported.setRuleCount(0);
    importDao.save(imported);

    int ruleCount = 0;
    for (DbcMessage message : messages) {
      List<DbcRule> rules = toRules(brand, message, imported.getUuid());
      ruleDao.replaceModule(brand, message.name(), message.canId(), rules);
      ruleCount += rules.size();
    }
    imported.setRuleCount(ruleCount);
    importDao.save(imported);
    return response(imported, messages.size(), false);
  }

  private DbcImportResponse response(DbcImport imported, int messageCount, boolean duplicate) {
    return DbcImportResponse.of()
        .brand(imported.getBrand())
        .fileName(imported.getFileName())
        .importUuid(imported.getUuid())
        .fileHash(imported.getFileHash())
        .ruleCount(imported.getRuleCount() == null ? 0 : imported.getRuleCount())
        .messageCount(messageCount)
        .duplicate(duplicate)
        .importedAt(imported.getImportedAt())
        .build();
  }

  private List<DbcRule> toRules(String brand, DbcMessage message, String importUuid) {
    List<DbcRule> rules = new ArrayList<>(message.signals().size());
    for (DbcSignal signal : message.signals()) {
      DbcRule rule = new DbcRule();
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
      rules.add(rule);
    }
    return rules;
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
