package org.entur.netex.validation.validator.xpath.rules;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.sf.saxon.s9api.XdmNode;
import org.entur.netex.validation.validator.DataLocation;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.ValidationRule;
import org.entur.netex.validation.validator.xpath.AbstractXPathValidationRule;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;
import org.entur.netex2.validation.NeTExValidator;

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

  private final int latestSupportedMajorVersion;
  private final Set<String> availableSchemaVersions;
  private final String latestSupportedVersion;

  /**
   * @param latestSupportedMajorVersion highest NeTEx major version to accept.
   */
  public ValidateSupportedNetexVersion(int latestSupportedMajorVersion) {
    this(latestSupportedMajorVersion, DeclaredNetexVersion.AVAILABLE_SCHEMA_VERSIONS);
  }

  /** Package-private: lets a test supply a schema set netex-java-model does not ship. */
  ValidateSupportedNetexVersion(
    int latestSupportedMajorVersion,
    Set<String> availableSchemaVersions
  ) {
    this.latestSupportedMajorVersion = latestSupportedMajorVersion;
    this.availableSchemaVersions = Set.copyOf(availableSchemaVersions);
    this.latestSupportedVersion =
      latestSupportedVersion(latestSupportedMajorVersion, this.availableSchemaVersions);
  }

  /**
   * The most recent version there is a schema for within the supported major versions, which is
   * the version to name to a data provider: with NeTEx 1 as the latest supported major version it
   * is {@code 1.16}, whatever NeTEx 2 schemas are available. When there is no such schema, the
   * major version itself is all there is to name.
   */
  private static String latestSupportedVersion(
    int latestSupportedMajorVersion,
    Set<String> availableSchemaVersions
  ) {
    return availableSchemaVersions
      .stream()
      .filter(version -> NetexVersionNumber.parse(version).isPresent())
      .filter(version ->
        NetexVersionNumber.parse(version).orElseThrow().major() <=
        latestSupportedMajorVersion
      )
      .max(
        Comparator.comparing(version -> NetexVersionNumber.parse(version).orElseThrow())
      )
      .orElse(String.valueOf(latestSupportedMajorVersion));
  }

  @Override
  public List<ValidationIssue> validate(XPathRuleValidationContext validationContext) {
    Objects.requireNonNull(validationContext);
    XdmNode publicationDelivery = validationContext.getXmlNode();
    DataLocation location = getXdmNodeLocation(
      validationContext.getFileName(),
      publicationDelivery
    );

    Optional<DeclaredNetexVersion> declaredVersion = DeclaredNetexVersion.of(
      publicationDelivery
    );
    if (declaredVersion.isEmpty()) {
      return List.of();
    }
    DeclaredNetexVersion schemaVersion = declaredVersion.get();

    // A major version above the latest supported one, whatever schemas are available.
    if (schemaVersion.isMajorVersionAbove(latestSupportedMajorVersion)) {
      return List.of(
        new ValidationIssue(
          UNSUPPORTED_MAJOR_VERSION_RULE,
          location,
          schemaVersion.version(),
          latestSupportedMajorVersion
        )
      );
    }

    // A declared version netex-java-model ships no schema for.
    if (!availableSchemaVersions.contains(schemaVersion.version())) {
      return List.of(
        new ValidationIssue(
          UNSUPPORTED_VERSION_RULE,
          location,
          schemaVersion.version(),
          latestSupportedVersion
        )
      );
    }

    return List.of();
  }

  @Override
  public ValidationRule rule() {
    return UNSUPPORTED_VERSION_RULE;
  }
}
