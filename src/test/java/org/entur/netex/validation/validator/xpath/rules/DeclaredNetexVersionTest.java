package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Set;
import net.sf.saxon.s9api.XdmNode;
import org.entur.netex.validation.test.xpath.support.XPathTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.rutebanken.netex.validation.NeTExValidator;

class DeclaredNetexVersionTest {

  /** The schema version is the first of the three segments of the version attribute. */
  @Test
  void theSchemaVersionIsTheFirstSegmentOfTheVersionAttribute() {
    assertEquals(
      Optional.of(new DeclaredNetexVersion("1.15")),
      DeclaredNetexVersion.of(publicationDelivery("1.15:NO-NeTEx-networktimetable:1.5"))
    );
  }

  /** Three segments, the first one empty, so the declared version is empty rather than absent. */
  @Test
  void anEmptyFirstSegmentIsAnEmptyVersionRatherThanNoVersion() {
    assertEquals(
      Optional.of(new DeclaredNetexVersion("")),
      DeclaredNetexVersion.of(publicationDelivery(":NO-NeTEx-networktimetable:1.5"))
    );
  }

  /** Anything but three colon-separated segments leaves no version to read. */
  @ParameterizedTest
  @ValueSource(
    strings = {
      "1.15",
      "1.15:NO-NeTEx-stops",
      "205",
      "1.15:NO-NeTEx-networktimetable:1.5:extra",
      ":",
      "",
    }
  )
  void aVersionAttributeThatIsNotThreeSegmentsHasNoVersion(String versionAttribute) {
    assertEquals(
      Optional.empty(),
      DeclaredNetexVersion.of(publicationDelivery(versionAttribute))
    );
  }

  @Test
  void aPublicationDeliveryWithNoVersionAttributeHasNoVersion() {
    XdmNode publicationDelivery = XPathTestSupport.parseDocument(
      "<PublicationDelivery xmlns=\"http://www.netex.org.uk/netex\"></PublicationDelivery>"
    );

    assertEquals(Optional.empty(), DeclaredNetexVersion.of(publicationDelivery));
  }

  /**
   * The version the enum carries is not always one a file can declare, so only the numeric part is
   * kept: the enum carries {@code 1.04beta}, and a file declares {@code 1.04}.
   */
  @ParameterizedTest
  @CsvSource({ "V1_0_4beta, 1.04", "v1_15, 1.15", "v1_16, 1.16" })
  void aSchemaIsDeclaredByItsNumericVersion(
    NeTExValidator.NetexVersion schemaVersion,
    String declaredVersion
  ) {
    assertEquals(
      new DeclaredNetexVersion(declaredVersion),
      DeclaredNetexVersion.of(schemaVersion)
    );
  }

  /** The available versions are the schemas netex-java-model ships, not a list maintained here. */
  @Test
  void theAvailableSchemaVersionsAreTheSchemasThatExist() {
    Set<String> availableSchemaVersions = DeclaredNetexVersion.AVAILABLE_SCHEMA_VERSIONS;

    assertEquals(
      NeTExValidator.NetexVersion.values().length,
      availableSchemaVersions.size()
    );
    assertTrue(
      availableSchemaVersions.contains("1.16"),
      "Expected a schema for 1.16, was: " + availableSchemaVersions
    );
    assertFalse(
      availableSchemaVersions.contains("1.17"),
      "Did not expect a schema for 1.17, was: " + availableSchemaVersions
    );
  }

  /**
   * Strictly above, and lenient about the rest of the version: {@code "2.x"} is a NeTEx 2 file even
   * though it cannot be ordered against another version.
   */
  @ParameterizedTest
  @CsvSource(
    {
      "2.0, 1, true",
      "2, 1, true",
      "2.x, 1, true",
      "205, 1, true",
      "1.16, 1, false",
      "2.0, 2, false",
      "., 1, false",
      "any, 1, false",
    }
  )
  void aMajorVersionIsAboveTheOneGiven(
    String version,
    int latestSupportedMajorVersion,
    boolean isAbove
  ) {
    assertEquals(
      isAbove,
      new DeclaredNetexVersion(version).isMajorVersionAbove(latestSupportedMajorVersion)
    );
  }

  /**
   * Ordered as numbers, so {@code 1.5} is below {@code 1.16} though it is above it as text. A
   * version that cannot be read as numbers is below nothing, on either side of the comparison.
   */
  @ParameterizedTest
  @CsvSource(
    {
      "1.15, 1.16, true",
      "1.5, 1.16, true",
      "1.04, 1.16, true",
      "1.16, 1.16, false",
      "1.16.1, 1.16, false",
      "1.17, 1.16, false",
      "2.0, 1.16, false",
      "1.x, 1.16, false",
      "., 1.16, false",
      "'', 1.16, false",
      "1.15, 1.x, false",
    }
  )
  void aVersionIsBelowAnother(String version, String other, boolean isBelow) {
    assertEquals(
      isBelow,
      new DeclaredNetexVersion(version).isBelow(new DeclaredNetexVersion(other))
    );
  }

  private static XdmNode publicationDelivery(String versionAttribute) {
    return XPathTestSupport.parseDocument(
      "<PublicationDelivery xmlns=\"http://www.netex.org.uk/netex\" version=\"%s\"></PublicationDelivery>".formatted(
          versionAttribute
        )
    );
  }
}
