package org.entur.netex.validation.validator.xpath.tree;

import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.xpath.ValidationTreeFactory;
import org.entur.netex.validation.validator.xpath.rules.ValidateNotExist;

/**
 * Construct a validation tree builder for rules applied at the PublicationDelivery level (top-level).
 */
public class DefaultRootValidationTreeFactory implements ValidationTreeFactory {

  public static final String CODE_VERSION_NON_NUMERIC = "VERSION_NON_NUMERIC";

  /**
   * From NeTEx 1.15 onwards, including 2.0, VehicleType uses the element order of
   * TransportTypePropertiesGroup, where EuroClass comes before ReversingDirection and
   * SelfPropelled. The order of VehicleTypePropertiesGroup, used in 1.13 and 1.14, places
   * EuroClass after them.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_7 = "NETEX_2_COMPATIBILITY_7";

  /**
   * NeTEx 2.0 adds the key PassengerCapacity_AnyVersionedKey on the fields @id and @version.
   * An xsd:key requires every field to be present, so every PassengerCapacity, including one
   * written inline in a VehicleType, needs both. 1.16 has no such constraint.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_8 = "NETEX_2_COMPATIBILITY_8";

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
      .withRule(
        new ValidateNotExist(
          ".//VehicleType[EuroClass[preceding-sibling::ReversingDirection or preceding-sibling::SelfPropelled]]",
          CODE_NETEX_2_COMPATIBILITY_7,
          "NeTEx 2 compatibility - EuroClass position in VehicleType",
          "EuroClass must come before ReversingDirection and SelfPropelled in VehicleType from NeTEx 1.15 onwards, including 2.0",
          Severity.WARNING
        )
      )
      .withRule(
        new ValidateNotExist(
          ".//PassengerCapacity[not(@id) or not(@version)]",
          CODE_NETEX_2_COMPATIBILITY_8,
          "NeTEx 2 compatibility - PassengerCapacity without id or version",
          "PassengerCapacity has no id or no version. NeTEx 2.0 requires both",
          Severity.WARNING
        )
      );
  }
}
