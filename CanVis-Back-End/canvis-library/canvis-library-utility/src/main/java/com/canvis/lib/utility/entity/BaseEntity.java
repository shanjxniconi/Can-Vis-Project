package com.canvis.lib.utility.entity;

import com.canvis.lib.utility.util.DateUtils;
import java.util.Date;
import java.util.UUID;
import javax.persistence.Column;
import javax.persistence.MappedSuperclass;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;

@MappedSuperclass
public abstract class BaseEntity extends IdEntity{

  @Column(name = "UUID")
  private String uuid;

  @Column(name = "DELETED")
  private Boolean deleted = false;

  @Column(name = "CREATED")
  private Date created = new Date();

  @Column(name = "UPDATED")
  private Date updated;

  public String getUuid() {
    return uuid;
  }

  public void setUuid(String uuid) {
    this.uuid = uuid;
  }

  public Boolean getDeleted() {
    return deleted;
  }

  public void setDeleted(Boolean deleted) {
    this.deleted = deleted;
  }

  public Date getCreated() {
    return created;
  }

  public void setCreated(Date created) {
    this.created = created;
  }

  public Date getUpdated() {
    return updated;
  }

  public void setUpdated(Date updated) {
    this.updated = updated;
  }

  public void verify() {

    if (StringUtils.isBlank(uuid)) {
      setUuid(UUID.randomUUID().toString());
    }

    if (created == null) {
      setCreated(new Date());
    }
  }

  public void checkUuid(String newUuid) {
    if (StringUtils.isNotBlank(newUuid) && !StringUtils.equalsIgnoreCase(this.uuid, newUuid)) {
      throw new IllegalStateException("UUID doesn't match");
    }
  }

  protected ToStringBuilder toStringHelper() {
    return super.toStringHelper()
        .append("uuid", uuid)
        .append("created", DateUtils.format(created, "n/a"))
        .append("updated", DateUtils.format(updated, "n/a"))
        .append("deleted", deleted);
  }

  @Override
  public String toString() {
    return toStringHelper().toString();
  }

  public void setCommonProperties() {
    Date now = new Date();
    if (created == null) {
      setCreated(now);
    }
    setUpdated(now);

    if (getUuid() == null) {
      setUuid(UUID.randomUUID().toString());
    }
  }

  public static class Builder {

    protected Long id;
    protected String uuid;
    protected Boolean deleted = false;
    protected Date created = new Date();
    protected Date updated;

    public static Builder of() {
      return new Builder();
    }

    @SuppressWarnings("unchecked")
    public <T extends Builder> T convert(Class<T> tClass) {
      return (T) this;
    }

    public Builder id(Long id) {
      this.id = id;
      return this;
    }

    public Builder uuid(String uuid) {
      this.uuid = uuid;
      return this;
    }

    public Builder deleted(Boolean deleted) {
      this.deleted = deleted;
      return this;
    }

    public Builder created(Date created) {
      this.created = created;
      return this;
    }

    public Builder updated(Date updated) {
      this.updated = updated;
      return this;
    }
  }
}
