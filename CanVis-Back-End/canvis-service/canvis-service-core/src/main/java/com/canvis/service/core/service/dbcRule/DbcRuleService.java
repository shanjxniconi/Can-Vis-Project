package com.canvis.service.core.service.dbcRule;

import com.canvis.lib.utility.dto.PageInfo;
import com.canvis.lib.utility.exception.DataNotFoundError;
import com.canvis.service.core.converters.dbcRule.DbcRuleConverter;
import com.canvis.service.core.dao.dbcRule.DbcRuleDaoImpl;
import com.canvis.service.core.dto.dbcRule.DbcRuleDto;
import com.canvis.service.core.dto.dbcRule.DbcRuleQuery;
import com.canvis.service.core.dto.dbcRule.DbcRuleRequest;
import com.canvis.service.core.entity.dbcRule.DbcRuleEntity;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Manual CRUD on CV_DBC_RULE, exposed under /core/dbc. */
@Service
public class DbcRuleService {

  private final DbcRuleDaoImpl ruleDao;

  public DbcRuleService(DbcRuleDaoImpl ruleDao) {
    this.ruleDao = ruleDao;
  }

  public DbcRuleDto getRule(String uuid) {
    if (!StringUtils.hasText(uuid)) {
      throw new IllegalArgumentException("uuid is required");
    }
    return DbcRuleConverter.toDto(ruleDao.findByUuid(uuid));
  }

  public List<DbcRuleDto> getRules(DbcRuleQuery query) {
    return ruleDao.list(query).stream().map(DbcRuleConverter::toDto).toList();
  }

  /**
   * Paged variant reserved for the future GraphQL layer. It is intentionally not
   * exposed over REST yet: /dbc/getRules returns the full filtered list.
   */
  public PageInfo<DbcRuleDto> getRulesPage(DbcRuleQuery query, PageInfo<?> pageInfo) {
    PageInfo<?> page = ruleDao.page(query, pageInfo);
    Object[] raw = page.data() == null ? new Object[0] : page.data();
    DbcRuleDto[] data = new DbcRuleDto[raw.length];
    for (int i = 0; i < raw.length; i++) {
      data[i] = DbcRuleConverter.toDto((DbcRuleEntity) raw[i]);
    }
    return new PageInfo<>(data, page.pageSize(), page.pageNum(), page.totalCount(),
        page.hasPreviousPage(), page.hasNextPage(), page.oriQuery());
  }

  @Transactional
  public DbcRuleDto add(DbcRuleRequest request) {
    DbcRuleValidator.validate(request);
    String brand = DbcRuleValidator.requireBrand(request.brand());
    if (ruleDao.exists(brand, request.canId(), request.ruleName())) {
      throw new IllegalArgumentException("rule already exists for brand/canId/ruleName");
    }
    DbcRuleEntity rule = new DbcRuleEntity();
    rule.setCommonProperties();
    DbcRuleConverter.apply(rule, normalized(request, brand));
    rule.setBrand(brand);
    return DbcRuleConverter.toDto(ruleDao.save(rule));
  }

  /**
   * Partial update, mirroring the GStar DAO convention: absent/blank fields keep
   * the stored value, id/uuid/brand are immutable. The merged result is validated
   * as a whole, so a patch cannot leave a row in an inconsistent state.
   */
  @Transactional
  public DbcRuleDto update(String uuid, DbcRuleRequest request) {
    if (!StringUtils.hasText(uuid)) {
      throw new IllegalArgumentException("uuid is required for update");
    }
    if (request == null) {
      throw new IllegalArgumentException("request body is required for update");
    }
    if (StringUtils.hasText(request.uuid()) && !uuid.equals(request.uuid())) {
      throw new IllegalArgumentException("uuid in path and body must match");
    }
    DbcRuleEntity rule = ruleDao.findByUuid(uuid);
    if (StringUtils.hasText(request.brand()) && !request.brand().trim().equals(rule.getBrand())) {
      throw new IllegalArgumentException("brand cannot be changed");
    }
    DbcRuleRequest merged = merge(rule, request);
    DbcRuleValidator.validate(merged);
    if (ruleDao.existsOther(rule.getBrand(), merged.canId(), merged.ruleName(), uuid)) {
      throw new IllegalArgumentException("rule already exists for brand/canId/ruleName");
    }
    DbcRuleConverter.apply(rule, normalized(merged, rule.getBrand()));
    rule.setUpdated(new Date());
    return DbcRuleConverter.toDto(ruleDao.save(rule));
  }

  /** Absent (null) or blank fields mean "keep the stored value". */
  private static DbcRuleRequest merge(DbcRuleEntity rule, DbcRuleRequest in) {
    return DbcRuleRequest.of()
        .brand(rule.getBrand())
        .msgName(text(in.msgName(), rule.getMsgName()))
        .transmitterName(text(in.transmitterName(), rule.getTransmitterName()))
        .msgDlc(value(in.msgDlc(), rule.getMsgDlc()))
        .canId(value(in.canId(), rule.getCanId()))
        .ruleName(text(in.ruleName(), rule.getRuleName()))
        .startBit(value(in.startBit(), rule.getStartBit()))
        .bitLength(value(in.bitLength(), rule.getBitLength()))
        .byteOrder(text(in.byteOrder(), rule.getByteOrder()))
        .signed(value(in.signed(), rule.getSigned()))
        .factor(value(in.factor(), rule.getFactor()))
        .offsetValue(value(in.offsetValue(), rule.getOffsetValue()))
        .minValue(value(in.minValue(), rule.getMinValue()))
        .maxValue(value(in.maxValue(), rule.getMaxValue()))
        .ruleUnit(text(in.ruleUnit(), rule.getRuleUnit()))
        .receivers(text(in.receivers(), rule.getReceivers()))
        .ruleFormula(text(in.ruleFormula(), rule.getRuleFormula()))
        .valJson(text(in.valJson(), rule.getValTxt()))
        .build();
  }

  private static <T> T value(T candidate, T current) {
    return candidate == null ? current : candidate;
  }

  private static String text(String candidate, String current) {
    return StringUtils.hasText(candidate) ? candidate : current;
  }

  @Transactional
  public int delete(String uuid) {
    if (!StringUtils.hasText(uuid)) {
      throw new IllegalArgumentException("uuid is required");
    }
    int deleted = ruleDao.delete(uuid);
    if (deleted == 0) {
      throw new DataNotFoundError("DBC rule not found: " + uuid);
    }
    return deleted;
  }

  @Transactional
  public int deleteBatch(List<String> uuids) {
    if (uuids == null || uuids.isEmpty()) {
      throw new IllegalArgumentException("uuids is required");
    }
    List<String> scoped = uuids.stream().filter(StringUtils::hasText).distinct().toList();
    if (scoped.isEmpty()) {
      throw new IllegalArgumentException("uuids is required");
    }
    int deleted = 0;
    for (String uuid : scoped) {
      deleted += delete(uuid);
    }
    return deleted;
  }

  /** Defaults the optional decode fields so the entity always has a valid row. */
  private DbcRuleRequest normalized(DbcRuleRequest request, String brand) {
    return DbcRuleRequest.of()
        .brand(brand)
        .msgName(request.msgName().trim())
        .transmitterName(request.transmitterName())
        .msgDlc(request.msgDlc())
        .canId(request.canId())
        .ruleName(request.ruleName().trim())
        .startBit(request.startBit())
        .bitLength(request.bitLength())
        .byteOrder(DbcRuleValidator.byteOrderOrThrow(request.byteOrder()))
        .signed(request.signed() == null ? Boolean.FALSE : request.signed())
        .factor(DbcRuleValidator.factorOrOne(request.factor()))
        .offsetValue(DbcRuleValidator.offsetOrZero(request.offsetValue()))
        .minValue(request.minValue())
        .maxValue(request.maxValue())
        .ruleUnit(request.ruleUnit())
        .receivers(request.receivers())
        .ruleFormula(request.ruleFormula() == null ? "" : request.ruleFormula())
        .valJson(StringUtils.hasText(request.valJson()) ? request.valJson() : null)
        .build();
  }

}
