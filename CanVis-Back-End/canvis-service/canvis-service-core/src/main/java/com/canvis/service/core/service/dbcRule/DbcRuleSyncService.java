package com.canvis.service.core.service.dbcRule;

import com.canvis.service.core.dao.dbcRule.DbcRuleDaoImpl;
import com.canvis.service.core.entity.dbcRule.DbcRuleEntity;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Diff-synchronizes one CAN module during a DBC import. Unlike the manual
 * partial update path, import fields are authoritative: matched rules are
 * overwritten in place, new rules are inserted, and stale imported rules are
 * deleted. Manual rules (no import_uuid) are protected by default.
 */
@Service
public class DbcRuleSyncService {

  private final DbcRuleDaoImpl ruleDao;

  public DbcRuleSyncService(DbcRuleDaoImpl ruleDao) {
    this.ruleDao = ruleDao;
  }

  @Transactional
  public SyncResult syncModule(String brand, Integer canId, List<DbcRuleEntity> incoming,
                               boolean overwriteManual) {
    Map<String, DbcRuleEntity> incomingByName = new LinkedHashMap<>();
    for (DbcRuleEntity rule : incoming) {
      if (incomingByName.putIfAbsent(rule.getRuleName(), rule) != null) {
        throw new IllegalArgumentException(
            "Duplicate signal rule in DBC file: brand=" + brand + ", canId=" + canId
                + ", ruleName=" + rule.getRuleName());
      }
    }

    List<DbcRuleEntity> existing = ruleDao.findByModule(brand, canId);
    Map<String, DbcRuleEntity> existingByName = new LinkedHashMap<>();
    for (DbcRuleEntity rule : existing) {
      existingByName.putIfAbsent(rule.getRuleName(), rule);
    }

    int added = 0;
    int updated = 0;
    int skippedManual = 0;
    int overwrittenManual = 0;
    for (DbcRuleEntity incomingRule : incoming) {
      DbcRuleEntity current = existingByName.get(incomingRule.getRuleName());
      if (current == null) {
        ruleDao.save(incomingRule);
        added++;
        continue;
      }
      boolean manual = !StringUtils.hasText(current.getImportUuid());
      if (manual && !overwriteManual) {
        skippedManual++;
        continue;
      }
      copyImportedFields(current, incomingRule);
      if (manual) {
        overwrittenManual++;
      }
      ruleDao.save(current);
      updated++;
    }

    List<String> staleImportedUuids = new ArrayList<>();
    int preservedManual = 0;
    for (DbcRuleEntity current : existing) {
      if (incomingByName.containsKey(current.getRuleName())) {
        continue;
      }
      if (!StringUtils.hasText(current.getImportUuid())) {
        preservedManual++;
        continue;
      }
      staleImportedUuids.add(current.getUuid());
    }
    int deleted = staleImportedUuids.isEmpty() ? 0 : ruleDao.deleteBatch(staleImportedUuids);
    return new SyncResult(added, updated, deleted, skippedManual, preservedManual,
        overwrittenManual);
  }

  private static void copyImportedFields(DbcRuleEntity target, DbcRuleEntity source) {
    target.setImportUuid(source.getImportUuid());
    target.setMsgName(source.getMsgName());
    target.setTransmitterName(source.getTransmitterName());
    target.setMsgDlc(source.getMsgDlc());
    target.setStartBit(source.getStartBit());
    target.setBitLength(source.getBitLength());
    target.setByteOrder(source.getByteOrder());
    target.setSigned(source.getSigned());
    target.setFactor(source.getFactor());
    target.setOffsetValue(source.getOffsetValue());
    target.setMinValue(source.getMinValue());
    target.setMaxValue(source.getMaxValue());
    target.setRuleUnit(source.getRuleUnit());
    target.setReceivers(source.getReceivers());
    target.setRuleFormula(source.getRuleFormula());
    target.setValTxt(source.getValTxt());
    target.setUpdated(new Date());
  }

  public record SyncResult(int added, int updated, int deleted, int skippedManual,
                           int preservedManual, int overwrittenManual) {
  }
}
