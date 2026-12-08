package org.entur.netex.validation.validator.xpath.rules;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.sf.saxon.s9api.XdmNode;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.ValidationRule;
import org.entur.netex.validation.validator.xpath.AbstractXPathValidationRule;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;
import org.rutebanken.netex.validation.NeTExValidator;

/**
 * Report a PublicationDelivery that declares a NeTEx schema version below a configured minimum.
 * The file is valid; the warning says its version is older than the consumer asks for.
 *
 * <p>Independent of {@link ValidateSupportedNetexVersion}: the two are registered and configured
 * separately, and neither knows what the other is configured with. A version that has no schema and
 * is also below the minimum is reported by both, which is accepted - each statement is true on its
 * own.
 *
 * <p>Not part of the default validation tree. A consumer registers it with the minimum it wants:
 * {@code rootValidationTreeBuilder().withRule(new ValidateMinimumNetexVersion(NetexVersion.v1_16))}.
 */
public class ValidateMinimumNetexVersion extends AbstractXPathValidationRule {

  public static final ValidationRule OUTDATED_VERSION_RULE = new ValidationRule(
    "OUTDATED_NETEX_VERSION",
    "Outdated NeTEx version",
    "NeTEx version %s is older than the minimum version %s",
    Severity.WARNING
  );

  private final DeclaredNetexVersion minimumVersion;

  /**
   * @param minimumVersion the oldest NeTEx version to accept without a warning.
   */
  public ValidateMinimumNetexVersion(NeTExValidator.NetexVersion minimumVersion) {
    Objects.requireNonNull(minimumVersion);
    this.minimumVersion = DeclaredNetexVersion.of(minimumVersion);
  }

  @Override
  public List<ValidationIssue> validate(XPathRuleValidationContext validationContext) {
    Objects.requireNonNull(validationContext);
    XdmNode publicationDelivery = validationContext.getXmlNode();

    Optional<DeclaredNetexVersion> declaredVersion = DeclaredNetexVersion.of(
      publicationDelivery
    );
    if (declaredVersion.isPresent() && declaredVersion.get().isBelow(minimumVersion)) {
      return List.of(
        new ValidationIssue(
          OUTDATED_VERSION_RULE,
          getXdmNodeLocation(validationContext.getFileName(), publicationDelivery),
          declaredVersion.get().version(),
          minimumVersion.version()
        )
      );
    }

    return List.of();
  }

  @Override
  public ValidationRule rule() {
    return OUTDATED_VERSION_RULE;
  }
}
