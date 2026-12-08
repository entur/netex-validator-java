package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class NetexVersionNumberTest {

  /**
   * A part that is not there counts as 0. {@code "1.04"} is a NeTEx version written with a leading
   * zero, and {@code "1."} has its trailing empty part dropped by split, leaving version 1.
   */
  @ParameterizedTest
  @CsvSource(
    { "2, 2, 0, 0", "1.16, 1, 16, 0", "1.16.1, 1, 16, 1", "1.04, 1, 4, 0", "1., 1, 0, 0" }
  )
  void parseReadsMajorMinorAndPatch(String version, int major, int minor, int patch) {
    assertEquals(
      Optional.of(new NetexVersionNumber(major, minor, patch)),
      NetexVersionNumber.parse(version)
    );
  }

  /**
   * No parts at all, a part that is not a number, or more parts than a patch version. None of these
   * can be ordered against another version.
   */
  @ParameterizedTest
  @ValueSource(
    strings = { ".", "..", "", "1.x", "1..2", ".1", "1.2.3.4", "any", "99999999999.1" }
  )
  void parseIsEmptyForAVersionThatIsNotThreeNumbers(String version) {
    assertEquals(Optional.empty(), NetexVersionNumber.parse(version));
  }

  /**
   * The major version needs only the first part to be a number: a file declaring {@code "2.x"} is
   * still a NeTEx 2 file, even though the version as a whole cannot be ordered.
   */
  @ParameterizedTest
  @CsvSource({ "2.x, 2", "2.0beta, 2", "1.16.1, 1", "205, 205", "2, 2" })
  void parseMajorReadsTheFirstPartAlone(String version, int major) {
    assertEquals(OptionalInt.of(major), NetexVersionNumber.parseMajor(version));
  }

  /** The first part is missing or is not a number, so there is no major version to read. */
  @ParameterizedTest
  @ValueSource(strings = { ".", "..", "any", "", "x.1" })
  void parseMajorIsEmptyWhenTheFirstPartIsNotANumber(String version) {
    assertEquals(OptionalInt.empty(), NetexVersionNumber.parseMajor(version));
  }

  /** A version that cannot be ordered as a whole can still have a major version. */
  @Test
  void aVersionCanHaveAMajorVersionWithoutBeingOrderable() {
    assertEquals(Optional.empty(), NetexVersionNumber.parse("2.x"));
    assertEquals(OptionalInt.of(2), NetexVersionNumber.parseMajor("2.x"));
  }

  /** Ordering compares the major version first, then the minor, then the patch. */
  @ParameterizedTest
  @CsvSource(
    {
      "1.15, 1.16",
      "1.5, 1.16",
      "1.04, 1.16",
      "1.16, 1.16.1",
      "1.16, 2.0",
      "1.16.1, 1.17",
    }
  )
  void aVersionIsOrderedBeforeALaterOne(String earlier, String later) {
    assertTrue(
      parse(earlier).compareTo(parse(later)) < 0,
      earlier + " should be ordered before " + later
    );
    assertTrue(
      parse(later).compareTo(parse(earlier)) > 0,
      later + " should be ordered after " + earlier
    );
  }

  /** A part that is not written counts as 0, so these are the same version. */
  @Test
  void aMissingPartIsTheSameAsZero() {
    assertEquals(0, parse("1.16").compareTo(parse("1.16.0")));
    assertEquals(0, parse("2").compareTo(parse("2.0.0")));
  }

  private static NetexVersionNumber parse(String version) {
    return NetexVersionNumber.parse(version).orElseThrow();
  }
}
