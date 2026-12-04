package org.entur.netex.validation.validator.xpath.tree;

import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.xpath.ValidationTreeFactory;
import org.entur.netex.validation.validator.xpath.rules.ValidateDuplicatedIdAndVersionInOrderedElements;
import org.entur.netex.validation.validator.xpath.rules.ValidateNoPublicationAttribute;
import org.entur.netex.validation.validator.xpath.rules.ValidateNotExist;

/**
 * Construct a validation tree builder for rules applied at the PublicationDelivery level (top-level).
 */
public class DefaultRootValidationTreeFactory implements ValidationTreeFactory {

  public static final String CODE_VERSION_NON_NUMERIC = "VERSION_NON_NUMERIC";

  /**
   * See {@link ValidateDuplicatedIdAndVersionInOrderedElements}.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_2 =
    ValidateDuplicatedIdAndVersionInOrderedElements.CODE;

  /**
   * See {@link ValidateNoPublicationAttribute}.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_3 =
    ValidateNoPublicationAttribute.CODE;

  /**
   * From NeTEx 1.15 onwards, including 2.0, VehicleType uses the element order of
   * TransportTypePropertiesGroup, where EuroClass comes before ReversingDirection and
   * SelfPropelled. The order of VehicleTypePropertiesGroup, used in 1.13 and 1.14, places
   * EuroClass after them.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_7 = "NETEX_2_COMPATIBILITY_7";

  @Override
  public ValidationTreeBuilder builder() {
    return new ValidationTreeBuilder("Root", "PublicationDelivery")
      .withRule(
        new ValidateNotExist(
          ".//*[@version != 'any' and number(@version) != number(@version)]",
          CODE_VERSION_NON_NUMERIC,
          "Non-numeric NeTEx version",
          "Non-numeric NeTEx version",
          Severity.WARNING
        )
      )
      .withRule(new ValidateDuplicatedIdAndVersionInOrderedElements())
      .withRule(new ValidateNoPublicationAttribute())
      .withRule(
        new ValidateNotExist(
          ".//VehicleType[EuroClass[preceding-sibling::ReversingDirection or preceding-sibling::SelfPropelled]]",
          CODE_NETEX_2_COMPATIBILITY_7,
          "NeTEx 2 compatibility - EuroClass position in VehicleType",
          "EuroClass must come before ReversingDirection and SelfPropelled in VehicleType from NeTEx 1.15 onwards, including 2.0",
          Severity.WARNING
        )
      );
  }
}
