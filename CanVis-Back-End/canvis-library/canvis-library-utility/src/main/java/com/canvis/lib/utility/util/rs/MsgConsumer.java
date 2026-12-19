package com.canvis.lib.utility.util.rs;

@FunctionalInterface
public interface MsgConsumer<T> {

  void process(T obj);
}
