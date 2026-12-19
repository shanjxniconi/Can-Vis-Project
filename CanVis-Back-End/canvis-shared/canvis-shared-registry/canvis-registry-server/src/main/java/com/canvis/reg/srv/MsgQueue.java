package com.canvis.reg.srv;

import com.canvis.reg.srv.data.Message;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum MsgQueue {

  Q ;

  private static final Logger logger = LoggerFactory.getLogger(MsgQueue.class);

  static MsgQueue ins() {
    return Q;
  }

  private final ConcurrentLinkedQueue<Message> queue = new ConcurrentLinkedQueue<>();

  void add(Message msg) {
    Optional.ofNullable(msg).ifPresent(m -> {
      queue.add(m);
      logger.debug("Added message [{}] to Queue, size=[{}]", m, size());
    });
  }

  Message poll() {
    Message msg = queue.poll();
    logger.debug("Polled message [{}] from Queue, size=[{}]", msg, size());
    return msg;
  }

  boolean isEmpty() {
    return queue.isEmpty();
  }

  boolean notEmpty() {
    return ! isEmpty();
  }

  int size() {
    return queue.size();
  }

  void clear() {
    queue.clear();
  }

}
