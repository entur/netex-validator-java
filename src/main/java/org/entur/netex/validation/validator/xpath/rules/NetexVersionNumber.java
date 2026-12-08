package org.entur.netex.validation.validator.xpath.rules;

import java.util.Comparator;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * A NeTEx version as numbers: {@code 1.16.1} is major 1, minor 16, patch 1.
 *
 * <p>Two versions can be ordered only when every part of both is a number, so {@code "1.x"} is
 * below nothing. The major version on its own is more forgiving, since a file declaring
 * {@code "2.x"} is still a NeTEx 2 file: see {@link #parseMajor}.
 */
record NetexVersionNumber(int major, int minor, int patch)
  implements Comparable<NetexVersionNumber> {
  private static final Comparator<NetexVersionNumber> ORDER = Comparator
    .comparingInt(NetexVersionNumber::major)
    .thenComparingInt(NetexVersionNumber::minor)
    .thenComparingInt(NetexVersionNumber::patch);

  /**
   * A version written as major, major.minor or major.minor.patch. A part that is not there counts
   * as 0, so {@code 1.16} and {@code 1.16.0} are the same version.
   */
  static Optional<NetexVersionNumber> parse(String version) {
    String[] parts = version.split("\\.");
    return switch (parts.length) {
      case 1 -> of(parts[0], "0", "0");
      case 2 -> of(parts[0], parts[1], "0");
      case 3 -> of(parts[0], parts[1], parts[2]);
      // No parts at all, as in ".", or more parts than a patch version.
      default -> Optional.empty();
    };
  }

  /**
   * The major version alone, which needs only the first part to be a number: 2 for {@code "2.x"}.
   * A version with no readable major version, as in {@code "."}, has none.
   */
  static OptionalInt parseMajor(String version) {
    String[] parts = version.split("\\.");
    if (parts.length == 0) {
      // No parts at all, as in ".", so there is no major version to read.
      return OptionalInt.empty();
    }
    try {
      return OptionalInt.of(Integer.parseInt(parts[0]));
    } catch (NumberFormatException e) {
      return OptionalInt.empty();
    }
  }

  /** A part that is not a number, as in {@code "1.x"}, leaves no version to order. */
  private static Optional<NetexVersionNumber> of(
    String major,
    String minor,
    String patch
  ) {
    try {
      return Optional.of(
        new NetexVersionNumber(
          Integer.parseInt(major),
          Integer.parseInt(minor),
          Integer.parseInt(patch)
        )
      );
    } catch (NumberFormatException e) {
      return Optional.empty();
    }
  }

  @Override
  public int compareTo(NetexVersionNumber other) {
    return ORDER.compare(this, other);
  }
}
