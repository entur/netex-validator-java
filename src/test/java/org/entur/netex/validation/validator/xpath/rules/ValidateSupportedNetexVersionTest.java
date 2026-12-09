package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.entur.netex.validation.test.xpath.support.TestValidationContextBuilder;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.xpath.ValidationTree;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;
import org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ValidateSupportedNetexVersionTest {

  private static final int LATEST_SUPPORTED_MAJOR_VERSION = 1;

  private final ValidateSupportedNetexVersion validateSupportedNetexVersion =
    new ValidateSupportedNetexVersion(LATEST_SUPPORTED_MAJOR_VERSION);

  /** Versions there is a schema for. {@code 1.04} is how the {@code 1.04beta} schema is declared. */
  @ParameterizedTest
  @ValueSource(strings = { "1.04", "1.08", "1.13", "1.15", "1.16" })
  void aVersionThereIsASchemaForIsAccepted(String schemaVersion) {
    assertEquals(List.of(), validate(schemaVersion + ":NO-NeTEx-networktimetable:1.5"));
  }

  /**
   * Supported major version, no schema. Above the latest supported, the other code applies.
   * {@code 1.16.1} is not a version netex2-java-model has a schema entry for: its {@code 1.16}
   * entry is the only one for that release.
   */
  @ParameterizedTest
  @ValueSource(strings = { "1.17", "1.5", "1.16.1" })
  void aVersionThereIsNoSchemaForIsReported(String schemaVersion) {
    List<ValidationIssue> issues = validate(
      schemaVersion + ":NO-NeTEx-networktimetable:1.5"
    );

    assertEquals(1, issues.size());
    ValidationIssue issue = issues.get(0);
    assertEquals("UNSUPPORTED_NETEX_VERSION", issue.rule().code());
    assertEquals(Severity.CRITICAL, issue.rule().severity());
    assertTrue(
      issue.message().contains(schemaVersion),
      "The message should name the version that is not supported, was: " + issue.message()
    );
  }

  /**
   * Three segments, no readable major version, so only the schema check applies. {@code "."} and
   * {@code ".."} split to an empty array, which must not reach an index.
   */
  @ParameterizedTest
  @ValueSource(strings = { ".", "..", "any", "" })
  void aSchemaVersionWithNoReadableMajorVersionIsReported(String schemaVersion) {
    List<ValidationIssue> issues = validate(
      schemaVersion + ":NO-NeTEx-networktimetable:1.5"
    );

    assertEquals(1, issues.size());
    assertEquals("UNSUPPORTED_NETEX_VERSION", issues.get(0).rule().code());
  }

  /**
   * A declared schema version whose major version is above the latest supported one. Only the
   * first part has to be a number, so {@code "2.x"} is a NeTEx 2 file even though the version as a
   * whole cannot be ordered against another.
   */
  @ParameterizedTest
  @ValueSource(strings = { "2", "2.0", "3.1", "205", "2.x" })
  void aMajorVersionAboveTheLatestSupportedIsReported(String schemaVersion) {
    List<ValidationIssue> issues = validate(
      schemaVersion + ":NO-NeTEx-networktimetable:1.5"
    );

    assertEquals(1, issues.size(), "Expected exactly one issue for: " + schemaVersion);
    ValidationIssue issue = issues.get(0);
    assertEquals("UNSUPPORTED_NETEX_MAJOR_VERSION", issue.rule().code());
    assertEquals(Severity.CRITICAL, issue.rule().severity());
    assertTrue(
      issue.message().startsWith("NeTEx version " + schemaVersion + " is"),
      "The message should name the schema version, not the whole attribute, was: " +
      issue.message()
    );
    assertTrue(
      issue.message().endsWith("major version is " + LATEST_SUPPORTED_MAJOR_VERSION),
      "The message should name the latest supported major version, was: " +
      issue.message()
    );
  }

  /**
   * The version named as the most recent supported one stays within the supported major versions,
   * although there is a NeTEx 2 schema.
   */
  @Test
  void theMostRecentSupportedVersionRespectsTheLatestSupportedMajorVersion() {
    assertEquals(
      "NeTEx version 1.17 is not supported. The most recent supported NeTEx version is 1.16",
      validate("1.17:NO-NeTEx-networktimetable:1.5").get(0).message()
    );
    assertEquals(
      "NeTEx version 1.17 is not supported. The most recent supported NeTEx version is 2.0",
      new ValidateSupportedNetexVersion(2)
        .validate(contextFor("1.17:NO-NeTEx-networktimetable:1.5"))
        .get(0)
        .message()
    );
  }

  /** Versions are ordered as numbers, so 1.9 is not more recent than 1.16. */
  @Test
  void theMostRecentSupportedVersionIsOrderedNumerically() {
    ValidateSupportedNetexVersion rule = new ValidateSupportedNetexVersion(
      LATEST_SUPPORTED_MAJOR_VERSION,
      Set.of("1.04", "1.9", "1.16", "2.0")
    );

    assertTrue(
      rule
        .validate(contextFor("1.17:NO-NeTEx-networktimetable:1.5"))
        .get(0)
        .message()
        .endsWith("NeTEx version is 1.16")
    );
  }

  /** A refused major version stays refused when a schema for it is available. */
  @Test
  void aRefusedVersionIsStillReportedWhenASchemaForItExists() {
    ValidateSupportedNetexVersion withSchemaForNetexTwo =
      new ValidateSupportedNetexVersion(
        LATEST_SUPPORTED_MAJOR_VERSION,
        Set.of("1.16", "2.0")
      );

    List<ValidationIssue> issues = withSchemaForNetexTwo.validate(
      contextFor("2.0:NO-NeTEx-networktimetable:2.0")
    );

    assertEquals(1, issues.size());
    assertEquals("UNSUPPORTED_NETEX_MAJOR_VERSION", issues.get(0).rule().code());
  }

  /**
   * Not three colon-separated segments, so there is no schema version to read and neither check
   * applies - the same reach as the schema selection. "2.0" and "2.0:NO-NeTEx-stops" are major
   * version 2 outside the three-segment form, and are deliberately not reported.
   */
  @ParameterizedTest
  @ValueSource(
    strings = {
      "1.15",
      "1.15:NO-NeTEx-stops",
      "any",
      "NO-NeTEx-stops:1.5",
      "205",
      "2.0",
      "2",
      "2.0:NO-NeTEx-stops",
      ":",
      "",
    }
  )
  void aVersionThatCannotBeReadIsNotReported(String versionAttribute) {
    assertEquals(List.of(), validate(versionAttribute));
  }

  @Test
  void aPublicationDeliveryWithNoVersionAttributeIsNotReported() {
    assertEquals(
      List.of(),
      validateSupportedNetexVersion.validate(
        contextForFragment(
          "<PublicationDelivery xmlns=\"http://www.netex.org.uk/netex\"></PublicationDelivery>"
        )
      )
    );
  }

  /**
   * Raising the ceiling to 2 stops it firing for a NeTEx 2 file; the schema check then accepts it,
   * since there is a 2.0 schema.
   */
  @Test
  void theLatestSupportedMajorVersionIsConfigurable() {
    String versionAttribute = "2.0:NO-NeTEx-networktimetable:2.0";

    assertEquals(
      "UNSUPPORTED_NETEX_MAJOR_VERSION",
      new ValidateSupportedNetexVersion(1)
        .validate(contextFor(versionAttribute))
        .get(0)
        .rule()
        .code()
    );
    assertEquals(
      List.of(),
      new ValidateSupportedNetexVersion(2).validate(contextFor(versionAttribute))
    );
  }

  /** One registration carries both checks, under the code rule() returns. */
  @Test
  void theTreeKnowsTheRuleUnderOneCode() {
    List<String> codes = rootTreeWithRule()
      .getRules()
      .stream()
      .map(rule -> rule.rule().code())
      .filter(code -> code.startsWith("UNSUPPORTED_NETEX"))
      .toList();

    assertEquals(List.of("UNSUPPORTED_NETEX_VERSION"), codes);
  }

  /** Selecting the rule by its registered code still yields an issue carrying the other code. */
  @Test
  void aMajorVersionAboveTheLatestSupportedIsReportedThroughTheTree() {
    List<ValidationIssue> issues = rootTreeWithRule()
      .validate(
        contextFor("2.0:NO-NeTEx-networktimetable:2.0"),
        ValidateSupportedNetexVersion.UNSUPPORTED_VERSION_RULE.code()
      );

    assertEquals(1, issues.size());
    assertEquals("UNSUPPORTED_NETEX_MAJOR_VERSION", issues.get(0).rule().code());
  }

  private static ValidationTree rootTreeWithRule() {
    return new DefaultRootValidationTreeFactory()
      .builder()
      .withRule(new ValidateSupportedNetexVersion(LATEST_SUPPORTED_MAJOR_VERSION))
      .build();
  }

  private List<ValidationIssue> validate(String versionAttribute) {
    return validateSupportedNetexVersion.validate(contextFor(versionAttribute));
  }

  private static XPathRuleValidationContext contextFor(String versionAttribute) {
    return contextForFragment(
      "<PublicationDelivery xmlns=\"http://www.netex.org.uk/netex\" version=\"%s\"></PublicationDelivery>".formatted(
          versionAttribute
        )
    );
  }

  private static XPathRuleValidationContext contextForFragment(String netexFragment) {
    return TestValidationContextBuilder.ofNetexFragment(netexFragment).build();
  }
}
