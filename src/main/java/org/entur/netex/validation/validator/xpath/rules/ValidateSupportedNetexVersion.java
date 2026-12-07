package org.entur.netex.validation.validator.xpath.rules;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import net.sf.saxon.s9api.QName;
import net.sf.saxon.s9api.XdmNode;
import org.entur.netex.validation.validator.DataLocation;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.ValidationRule;
import org.entur.netex.validation.validator.xpath.AbstractXPathValidationRule;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;
import org.rutebanken.netex.validation.NeTExValidator;

/**
 * Validate the NeTEx schema version declared by the PublicationDelivery. Without it an unsupported
 * version goes unreported: {@code NetexSchemaValidator} falls back to {@link NeTExValidator#LATEST}
 * and validates the file against a schema it does not declare.
 *
 * <p>Two checks, in this order. {@link #UNSUPPORTED_MAJOR_VERSION_RULE} refuses a major version above
 * the configured latest supported one, reading nothing derived from {@link NeTExValidator.NetexVersion}
 * so that shipping a schema for such a version does not make it acceptable.
 * {@link #UNSUPPORTED_VERSION_RULE} then requires a version there is a schema for.
 *
 * <p>Only {@link #UNSUPPORTED_VERSION_RULE} reaches {@code getRules()}, since {@link #rule()} returns
 * one rule, but issues carrying either code are reported.
 *
 * <p>Not part of the default validation tree. A consumer registers it with the major version it
 * supports: {@code rootValidationTreeBuilder().withRule(new ValidateSupportedNetexVersion(1))}.
 */
public class ValidateSupportedNetexVersion extends AbstractXPathValidationRule {

  public static final ValidationRule UNSUPPORTED_VERSION_RULE = new ValidationRule(
    "UNSUPPORTED_NETEX_VERSION",
    "Unsupported NeTEx version",
    "NeTEx version %s is not supported. The most recent supported NeTEx version is %s",
    Severity.CRITICAL
  );

  public static final ValidationRule UNSUPPORTED_MAJOR_VERSION_RULE = new ValidationRule(
    "UNSUPPORTED_NETEX_MAJOR_VERSION",
    "Unsupported NeTEx major version",
    "NeTEx version %s is not supported. The most recent supported NeTEx major version is %s",
    Severity.CRITICAL
  );

  private static final QName VERSION_ATTRIBUTE = new QName("version");

  /**
   * The versions a file may declare, from the schemas netex-java-model ships. The enum names the
   * schema folder, so only the numeric part is kept: {@code 1.04beta} is declared as {@code 1.04}.
   */
  private static final Set<String> AVAILABLE_SCHEMA_VERSIONS = Arrays
    .stream(NeTExValidator.NetexVersion.values())
    .map(netexVersion -> netexVersion.toString().replaceAll("[^0-9.]", ""))
    .collect(Collectors.toUnmodifiableSet());

  private final int latestSupportedMajorVersion;
  private final Set<String> availableSchemaVersions;

  /**
   * @param latestSupportedMajorVersion highest NeTEx major version to accept.
   */
  public ValidateSupportedNetexVersion(int latestSupportedMajorVersion) {
    this(latestSupportedMajorVersion, AVAILABLE_SCHEMA_VERSIONS);
  }

  /** Package-private: lets a test supply a schema set netex-java-model does not ship. */
  ValidateSupportedNetexVersion(
    int latestSupportedMajorVersion,
    Set<String> availableSchemaVersions
  ) {
    this.latestSupportedMajorVersion = latestSupportedMajorVersion;
    this.availableSchemaVersions = Set.copyOf(availableSchemaVersions);
  }

  @Override
  public List<ValidationIssue> validate(XPathRuleValidationContext validationContext) {
    Objects.requireNonNull(validationContext);
    XdmNode publicationDelivery = validationContext.getXmlNode();
    String versionAttribute = publicationDelivery.getAttributeValue(VERSION_ATTRIBUTE);
    DataLocation location = getXdmNodeLocation(
      validationContext.getFileName(),
      publicationDelivery
    );

    Optional<String> schemaVersion = schemaVersionSegment(versionAttribute);
    if (schemaVersion.isEmpty()) {
      return List.of();
    }

    // A major version above the latest supported one, whatever schemas are available.
    OptionalInt majorVersion = majorVersion(schemaVersion.get());
    if (
      majorVersion.isPresent() && majorVersion.getAsInt() > latestSupportedMajorVersion
    ) {
      return List.of(
        new ValidationIssue(
          UNSUPPORTED_MAJOR_VERSION_RULE,
          location,
          schemaVersion.get(),
          latestSupportedMajorVersion
        )
      );
    }

    // A declared version netex-java-model ships no schema for.
    if (!availableSchemaVersions.contains(schemaVersion.get())) {
      return List.of(
        new ValidationIssue(
          UNSUPPORTED_VERSION_RULE,
          location,
          schemaVersion.get(),
          NeTExValidator.LATEST
        )
      );
    }

    return List.of();
  }

  /**
   * The first of exactly three colon-separated segments, as in
   * {@code "1.15:NO-NeTEx-networktimetable:1.5"}. Same split as
   * {@code NetexSchemaRepository.getSchemaVersion}, so a version this cannot read is one the schema
   * validation cannot select a schema for either.
   */
  private static Optional<String> schemaVersionSegment(String versionAttribute) {
    if (versionAttribute == null) {
      return Optional.empty();
    }
    String[] segments = versionAttribute.split(":");
    return segments.length == 3 ? Optional.of(segments[0]) : Optional.empty();
  }

  /**
   * The major version: 1 for {@code "1.16.1"}, 2 for {@code "2.0"}. The limit keeps the leading
   * empty string, which {@code split} would otherwise drop, leaving an empty array for {@code "."}.
   */
  private static OptionalInt majorVersion(String schemaVersion) {
    try {
      return OptionalInt.of(Integer.parseInt(schemaVersion.split("\\.", 2)[0]));
    } catch (NumberFormatException e) {
      return OptionalInt.empty();
    }
  }

  @Override
  public ValidationRule rule() {
    return UNSUPPORTED_VERSION_RULE;
  }
}
