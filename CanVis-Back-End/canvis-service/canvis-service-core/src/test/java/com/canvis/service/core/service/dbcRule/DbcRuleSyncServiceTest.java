package com.canvis.service.core.service.dbcRule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.canvis.service.core.dao.dbcRule.DbcRuleDaoImpl;
import com.canvis.service.core.entity.dbcRule.DbcRuleEntity;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DbcRuleSyncServiceTest {

  @Mock
  private DbcRuleDaoImpl ruleDao;

  @InjectMocks
  private DbcRuleSyncService syncService;

  @Test
  void insertsNewRules() {
    DbcRuleEntity a = rule("A", null);
    DbcRuleEntity b = rule("B", null);
    when(ruleDao.findByModule("Mazda", 120)).thenReturn(List.of());

    DbcRuleSyncService.SyncResult result =
        syncService.syncModule("Mazda", 120, List.of(a, b), false);

    assertEquals(new DbcRuleSyncService.SyncResult(2, 0, 0, 0, 0, 0), result);
    verify(ruleDao).save(a);
    verify(ruleDao).save(b);
    verify(ruleDao, never()).deleteBatch(anyList());
  }

  @Test
  void updatesImportedRuleInPlaceAndPreservesIdentity() {
    Date created = new Date(1000L);
    DbcRuleEntity existing = rule("A", "old-import");
    existing.setId(1001L);
    existing.setUuid("uuid-A");
    existing.setCreated(created);
    existing.setUpdated(created);
    existing.setMsgName("OLD_MSG");
    existing.setStartBit(1);

    DbcRuleEntity incoming = rule("A", "new-import");
    incoming.setMsgName("NEW_MSG");
    incoming.setStartBit(5);
    incoming.setRuleUnit("km/h");
    incoming.setValTxt("[{\"value\":0,\"text\":\"Off\"}]");
    when(ruleDao.findByModule("Mazda", 120)).thenReturn(List.of(existing));

    DbcRuleSyncService.SyncResult result =
        syncService.syncModule("Mazda", 120, List.of(incoming), false);

    assertEquals(new DbcRuleSyncService.SyncResult(0, 1, 0, 0, 0, 0), result);
    verify(ruleDao).save(existing);
    assertEquals(1001L, existing.getId());
    assertEquals("uuid-A", existing.getUuid());
    assertSame(created, existing.getCreated());
    assertNotNull(existing.getUpdated());
    assertEquals("new-import", existing.getImportUuid());
    assertEquals("NEW_MSG", existing.getMsgName());
    assertEquals(5, existing.getStartBit());
    assertEquals("km/h", existing.getRuleUnit());
    assertEquals("[{\"value\":0,\"text\":\"Off\"}]", existing.getValTxt());
    verify(ruleDao, never()).save(incoming);
  }

  @Test
  void protectsManualRulesAndDeletesOnlyStaleImportedRules() {
    DbcRuleEntity manualConflict = rule("C", null);
    DbcRuleEntity manualStale = rule("D", null);
    DbcRuleEntity importedStale = rule("B", "old-import");
    importedStale.setUuid("uuid-B");
    DbcRuleEntity incomingC = rule("C", "new-import");
    DbcRuleEntity incomingE = rule("E", "new-import");
    when(ruleDao.findByModule("Mazda", 120))
        .thenReturn(List.of(manualConflict, manualStale, importedStale));
    when(ruleDao.deleteBatch(List.of("uuid-B"))).thenReturn(1);

    DbcRuleSyncService.SyncResult result =
        syncService.syncModule("Mazda", 120, List.of(incomingC, incomingE), false);

    assertEquals(new DbcRuleSyncService.SyncResult(1, 0, 1, 1, 1, 0), result);
    verify(ruleDao).save(incomingE);
    verify(ruleDao, never()).save(manualConflict);
    verify(ruleDao).deleteBatch(List.of("uuid-B"));
  }

  @Test
  void overwritesManualConflictOnlyWhenExplicitlyRequested() {
    DbcRuleEntity manualConflict = rule("C", null);
    manualConflict.setId(1001L);
    manualConflict.setUuid("uuid-C");
    DbcRuleEntity manualStale = rule("D", null);
    DbcRuleEntity incomingC = rule("C", "new-import");
    incomingC.setStartBit(7);
    when(ruleDao.findByModule("Mazda", 120))
        .thenReturn(List.of(manualConflict, manualStale));

    DbcRuleSyncService.SyncResult result =
        syncService.syncModule("Mazda", 120, List.of(incomingC), true);

    assertEquals(new DbcRuleSyncService.SyncResult(0, 1, 0, 0, 1, 1), result);
    verify(ruleDao).save(manualConflict);
    assertEquals(1001L, manualConflict.getId());
    assertEquals("uuid-C", manualConflict.getUuid());
    assertEquals("new-import", manualConflict.getImportUuid());
    assertEquals(7, manualConflict.getStartBit());
  }

  @Test
  void rejectsDuplicateRuleNamesInOneModule() {
    DbcRuleEntity a1 = rule("A", "new-import");
    DbcRuleEntity a2 = rule("A", "new-import");
    assertThrows(IllegalArgumentException.class,
        () -> syncService.syncModule("Mazda", 120, List.of(a1, a2), false));
  }

  private static DbcRuleEntity rule(String ruleName, String importUuid) {
    DbcRuleEntity rule = new DbcRuleEntity();
    rule.setBrand("Mazda");
    rule.setMsgName("HS_ABS");
    rule.setTransmitterName("HS_ABS");
    rule.setMsgDlc(8);
    rule.setCanId(120);
    rule.setRuleName(ruleName);
    rule.setStartBit(0);
    rule.setBitLength(8);
    rule.setByteOrder("MOTOROLA");
    rule.setSigned(false);
    rule.setFactor(BigDecimal.ONE);
    rule.setOffsetValue(BigDecimal.ZERO);
    rule.setMinValue(BigDecimal.ZERO);
    rule.setMaxValue(BigDecimal.ONE);
    rule.setRuleUnit("");
    rule.setReceivers("Vector__XXX");
    rule.setRuleFormula("0|8@0+ (1,0) [0|1] \"\" Vector__XXX");
    rule.setImportUuid(importUuid);
    return rule;
  }
}
