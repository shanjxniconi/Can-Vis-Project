package com.canvis.lib.spring.jpa;

import org.hibernate.dialect.MySQL8Dialect;
import org.hibernate.dialect.function.SQLFunctionTemplate;
import org.hibernate.type.StandardBasicTypes;

public class CanvisMySQLDialect extends MySQL8Dialect {

  public CanvisMySQLDialect() {
    super();
    registerFunction("regexp",
        new SQLFunctionTemplate(StandardBasicTypes.NUMERIC_BOOLEAN, "?1 regexp ?2"));
    registerFunction("bitwiseANDOperation",
        new SQLFunctionTemplate(StandardBasicTypes.NUMERIC_BOOLEAN, "?1 & ?2"));
  }
}
