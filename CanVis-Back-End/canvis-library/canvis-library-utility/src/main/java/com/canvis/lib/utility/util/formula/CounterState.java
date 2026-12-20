package com.canvis.lib.utility.util.formula;

import java.math.BigInteger;

/**
 * Per-series wrap counter state. It is intentionally not stored on an entity:
 * callers keep one instance for each CSV analysis and series, and discard it
 * when the analysis starts or finishes.
 */
public final class CounterState {

  private BigInteger lastRaw;
  private BigInteger jumpCount = BigInteger.ZERO;

  /**
   * Feeds the next unsigned raw bit value and returns the signed jump count.
   * A jump larger than half the range in the negative direction is an upward
   * wrap ({@code 65535 -> 0}, count +1); the opposite direction is a downward
   * wrap (count -1).
   */
  public BigInteger update(BigInteger currentRaw, int bits) {
    if (currentRaw == null) {
      throw new IllegalArgumentException("raw value is required");
    }
    if (bits < 1 || bits > 64) {
      throw new IllegalArgumentException("counter bits must be between 1 and 64");
    }
    BigInteger modulus = BigInteger.ONE.shiftLeft(bits);
    if (currentRaw.signum() < 0 || currentRaw.compareTo(modulus) >= 0) {
      throw new IllegalArgumentException("raw value is out of range for " + bits + " bits");
    }
    if (lastRaw != null) {
      BigInteger half = modulus.shiftRight(1);
      BigInteger diff = currentRaw.subtract(lastRaw);
      if (diff.compareTo(half.negate()) < 0) {
        jumpCount = jumpCount.add(BigInteger.ONE);
      } else if (diff.compareTo(half) > 0) {
        jumpCount = jumpCount.subtract(BigInteger.ONE);
      }
    }
    lastRaw = currentRaw;
    return jumpCount;
  }

  public BigInteger jumpCount() {
    return jumpCount;
  }

  public BigInteger lastRaw() {
    return lastRaw;
  }
}
