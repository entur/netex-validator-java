package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.entur.netex.validation.test.xpath.support.TestValidationContextBuilder;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.rutebanken.netex.validation.NeTExValidator;

class ValidateMinimumNetexVersionTest {

  private final ValidateMinimumNetexVersion validateMinimumNetexVersion =
    new ValidateMinimumNetexVersion(NeTExValidator.NetexVersion.v1_16);

  /**
   * Versions below 1.16. {@code 1.04} is how the {@code 1.04beta} schema is declared, and
   * {@code 1.5} is below 1.16 as a number though above it as text.
   */
  @ParameterizedTest
  @ValueSource(strings = { "1.04", "1.08", "1.13", "1.15", "1.5" })
  void aVersionBelowTheMinimumIsReported(String schemaVersion) {
    List<ValidationIssue> issues = validate(
      schemaVersion + ":NO-NeTEx-networktimetable:1.5"
    );

    assertEquals(1, issues.size(), "Expected exactly one issue for: " + schemaVersion);
    ValidationIssue issue = issues.get(0);
    assertEquals("OUTDATED_NETEX_VERSION", issue.rule().code());
    assertEquals(Severity.WARNING, issue.rule().severity());
    assertTrue(
      issue.message().contains(schemaVersion) && issue.message().contains("1.16"),
      "The message should name both versions, was: " + issue.message()
    );
  }

  /** At or above the minimum. {@code 1.16.1} is a patch of the minimum, so it is not below it. */
  @ParameterizedTest
  @ValueSource(strings = { "1.16", "1.16.1", "1.17", "2.0" })
  void aVersionAtOrAboveTheMinimumIsNotReported(String schemaVersion) {
    assertEquals(List.of(), validate(schemaVersion + ":NO-NeTEx-networktimetable:1.5"));
  }

  /**
   * Three segments, but no version that can be ordered against the minimum. {@code "1.x"} has a
   * readable major version and is still not ordered, since ordering needs every part.
   */
  @ParameterizedTest
  @ValueSource(strings = { ".", "..", "any", "1.x", "1.2.3.4", "" })
  void aVersionThatCannotBeComparedIsNotReported(String schemaVersion) {
    assertEquals(List.of(), validate(schemaVersion + ":NO-NeTEx-networktimetable:1.5"));
  }

  /** Not three colon-separated segments, so there is no version to read. */
  @ParameterizedTest
  @ValueSource(strings = { "1.15", "1.15:NO-NeTEx-stops", "205", "" })
  void aVersionThatCannotBeReadIsNotReported(String versionAttribute) {
    assertEquals(List.of(), validate(versionAttribute));
  }

  @Test
  void aPublicationDeliveryWithNoVersionAttributeIsNotReported() {
    assertEquals(
      List.of(),
      validateMinimumNetexVersion.validate(
        contextForFragment(
          "<PublicationDelivery xmlns=\"http://www.netex.org.uk/netex\"></PublicationDelivery>"
        )
      )
    );
  }

  /** The minimum is the consumer's to set. At 1.13, a 1.15 file is no longer reported. */
  @Test
  void theMinimumVersionIsConfigurable() {
    ValidateMinimumNetexVersion minimumOfThirteen = new ValidateMinimumNetexVersion(
      NeTExValidator.NetexVersion.v1_13
    );
    String versionAttribute = "1.15:NO-NeTEx-networktimetable:1.5";

    assertEquals(1, validate(versionAttribute).size());
    assertEquals(List.of(), minimumOfThirteen.validate(contextFor(versionAttribute)));
  }

  private List<ValidationIssue> validate(String versionAttribute) {
    return validateMinimumNetexVersion.validate(contextFor(versionAttribute));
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
