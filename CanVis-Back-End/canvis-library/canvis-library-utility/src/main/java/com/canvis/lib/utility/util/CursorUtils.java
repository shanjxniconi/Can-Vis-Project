package com.canvis.lib.utility.util;

import com.canvis.lib.utility.exception.InvalidClientRequestException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Opaque cursor helpers used by cursor based pagination. The cursor is a
 * base64 encoded numeric id — never expose raw ids to the client.
 */
public final class CursorUtils {

  private CursorUtils() {
  }

  public static String encodeCursor(Long id) {
    if (id == null) {
      return null;
    }
    return Base64.getUrlEncoder().withoutPadding()
        .encodeToString(String.valueOf(id).getBytes(StandardCharsets.UTF_8));
  }

  public static Long decodeCursorToLong(String cursor) {
    if (cursor == null || cursor.isBlank()) {
      return null;
    }
    try {
      return Long.valueOf(new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8));
    } catch (IllegalArgumentException e) {
      throw new InvalidClientRequestException("Invalid cursor for input: [" + cursor + "]");
    }
  }
}
