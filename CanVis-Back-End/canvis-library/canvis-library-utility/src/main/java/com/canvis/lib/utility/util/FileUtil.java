package com.canvis.lib.utility.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FileUtil {
  
  private static final Logger logger = LoggerFactory.getLogger(FileUtil.class);
  
  public static boolean existsDir(String dir) {
    File f = new File(dir);
    return f.exists() && f.isDirectory();
  }
  
  public static boolean exists(String targetFile) {
    File f = new File(targetFile);
    return f.exists() && f.isFile();
  }
  
  public static byte[] toBytes(InputStream is) {
    try {
      return IOUtils.toByteArray(is);
    } catch (Exception e) {
      logger.error("Failed to read file size.");
      throw new IllegalStateException(e);
    }
  }
  
  public static int size(byte[] bytes) {
    return bytes.length;
  }
  
  public static int size(InputStream is) {
    try {
      return is.available();
    } catch (IOException e) {
      logger.error("Failed to read file size.");
      throw new IllegalStateException(e);
    }
  }
  
  public static String checksum(byte[] bytes) {
    return DigestUtils.sha256Hex(bytes);
  }
  
  public static String checksum(InputStream is) {
    try {
      return DigestUtils.sha256Hex(is);
    } catch (IOException e) {
      logger.error("Failed to calculate file checksum.");
      throw new IllegalStateException(e);
    }
  }
  
  public static void saveTo(byte[] bytes, String targetFile) {
    try (OutputStream os = new FileOutputStream(targetFile)) {
      int pos = 0;
      while (pos < bytes.length) {
        int bytesRead = Math.min(8 * 1204, bytes.length - pos);
        byte[] buffer = Arrays.copyOfRange(bytes, pos, pos + bytesRead);
        os.write(buffer, 0, bytesRead);
        pos += bytesRead;
      }
    } catch (IOException ex) {
      logger.error("Failed to save to " + targetFile + ".");
      throw new IllegalStateException(ex);
    }
  }

  public static void appendTo(byte[] bytes, String targetFile) {
    try (OutputStream os = new FileOutputStream(targetFile, true)) {
      int pos = 0;
      while (pos < bytes.length) {
        int bytesRead = Math.min(8 * 1204, bytes.length - pos);
        byte[] buffer = Arrays.copyOfRange(bytes, pos, pos + bytesRead);
        os.write(buffer, 0, bytesRead);
        pos += bytesRead;
      }
    } catch (IOException ex) {
      logger.error("Failed to save to " + targetFile + ".");
      throw new IllegalStateException(ex);
    }
  }
  
  public static void saveTo(InputStream is, String targetFile) {
    try (OutputStream os = new FileOutputStream(targetFile)) {
      byte[] buffer = new byte[8 * 1024];
      int bytesRead;
      while ((bytesRead = is.read(buffer)) != -1) {
        os.write(buffer, 0, bytesRead);
      }
    } catch (IOException ex) {
      logger.error("Failed to save to " + targetFile + ".");
      throw new IllegalStateException(ex);
    }
  }
  
  public static void delete(String targetFile) {
    File f = new File(targetFile);
    f.deleteOnExit();
  }
  
}
