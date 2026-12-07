package org.entur.netex.validation.validator.xpath.tree;

import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.xpath.ValidationTreeFactory;
import org.entur.netex.validation.validator.xpath.rules.ValidateDataSourceRefAttribute;
import org.entur.netex.validation.validator.xpath.rules.ValidateDataSourceRefInSameFile;
import org.entur.netex.validation.validator.xpath.rules.ValidateDuplicatedIdAndVersionInOrderedElements;
import org.entur.netex.validation.validator.xpath.rules.ValidateDuplicatedOperatingDayCalendarDate;
import org.entur.netex.validation.validator.xpath.rules.ValidateNotExist;

/**
 * Construct a validation tree builder for rules applied at the PublicationDelivery level (top-level).
 */
public class DefaultRootValidationTreeFactory implements ValidationTreeFactory {

  public static final String CODE_VERSION_NON_NUMERIC = "VERSION_NON_NUMERIC";

  /**
   * In NeTEx 2.0, the order attribute changes from xsd:integer (or xsd:nonNegativeInteger) to
   * xsd:positiveInteger on assignments and on most other ordered elements (AlternativeName,
   * JourneyPart, PointOnLink references, ...): 0 and negative values are rejected.
   * The only elements whose order is not a positive integer in NeTEx 2.0 are Via,
   * PathInstruction and RechargingStep, which are therefore ignored.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_1 = "NETEX_2_COMPATIBILITY_1";

  /**
   * See {@link ValidateDuplicatedIdAndVersionInOrderedElements}.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_2 =
    ValidateDuplicatedIdAndVersionInOrderedElements.CODE;

  /**
   * An element carries a publication attribute.
   * <p>
   * The publication attribute on VersionOfObjectStructure is an addition of the Entur NeTEx 1.x
   * schema. It was rejected by CEN (NeTEx-CEN/NeTEx#899) and does not exist in NeTEx 2.0, so any
   * element that carries it is invalid under 2.0, including publication="public", which is the
   * default value and has no effect.
   * <p>
   * publication="restricted" is still needed in NeTEx 1.x to restrict the publication of school bus
   * services (see {@link org.entur.netex.validation.validator.xpath.rules.ValidateRestrictedPublicationOnServiceJourney}
   * and {@link org.entur.netex.validation.validator.xpath.rules.ValidateSchoolBusWithoutRestrictedPublicationOnServiceJourney}).
   * The message therefore only states that NeTEx 2.0 does not define the attribute, and does not
   * ask for its removal.
   * <p>
   * One issue is reported for each element that carries the attribute.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_3 = "NETEX_2_COMPATIBILITY_3";

  /**
   * See {@link ValidateDataSourceRefInSameFile}.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_4 =
    ValidateDataSourceRefInSameFile.CODE;

  /**
   * See {@link ValidateDataSourceRefAttribute}.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_5 =
    ValidateDataSourceRefAttribute.CODE;

  /**
   * In 1.16, ResourceFrame/vehicles (vehiclesInFrame_RelStructure) accepts a choice of
   * TrainElement and Vehicle. In 2.0 it accepts only Vehicle: TrainElement belongs in
   * ResourceFrame/trainElementTypes (trainElementTypesInFrame_RelStructure, together with
   * TractiveElementType and TrailingElementType).
   * <p>
   * One issue is reported for each TrainElement.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_6 = "NETEX_2_COMPATIBILITY_6";

  /**
   * From NeTEx 1.15 onwards, including 2.0, VehicleType uses the element order of
   * TransportTypePropertiesGroup, where EuroClass comes before ReversingDirection,
   * SelfPropelled and TypeOfFuel. The order of VehicleTypePropertiesGroup, used in 1.13 and
   * 1.14, places EuroClass after them.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_7 = "NETEX_2_COMPATIBILITY_7";

  /**
   * NeTEx 2.0 adds the key PassengerCapacity_AnyVersionedKey on the fields @id and @version.
   * An xsd:key requires every field to be present, so every PassengerCapacity, including one
   * written inline in a VehicleType, needs both. 1.16 has no such constraint.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_8 = "NETEX_2_COMPATIBILITY_8";

  /**
   * See {@link ValidateDuplicatedOperatingDayCalendarDate}.
   */
  public static final String CODE_NETEX_2_COMPATIBILITY_9 =
    ValidateDuplicatedOperatingDayCalendarDate.CODE;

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
          ".//*[@order and number(@order) < 1 and not(self::n:Via or self::n:PathInstruction or self::n:RechargingStep)]",
          CODE_NETEX_2_COMPATIBILITY_1,
          "NeTEx 2 compatibility - Order attribute lower than 1",
          "Order attribute lower than 1, which NeTEx 2.0 rejects",
          Severity.WARNING
        )
      )
      .withRule(new ValidateDuplicatedIdAndVersionInOrderedElements())
      .withRule(
        new ValidateNotExist(
          ".//*[@publication]",
          CODE_NETEX_2_COMPATIBILITY_3,
          "NeTEx 2 compatibility - publication attribute",
          "Publication attribute, which NeTEx 2.0 does not define",
          Severity.WARNING
        )
      )
      .withRule(new ValidateDataSourceRefInSameFile())
      .withRule(
        new ValidateNotExist(
          ".//ResourceFrame/vehicles/TrainElement",
          CODE_NETEX_2_COMPATIBILITY_6,
          "NeTEx 2 compatibility - TrainElement in vehicles",
          "TrainElement is declared in ResourceFrame/vehicles. NeTEx 2.0 accepts only Vehicle there; TrainElement belongs in ResourceFrame/trainElementTypes",
          Severity.WARNING
        )
      )
      .withRule(new ValidateDataSourceRefAttribute())
      .withRule(
        new ValidateNotExist(
          ".//VehicleType[EuroClass[preceding-sibling::ReversingDirection or preceding-sibling::SelfPropelled or preceding-sibling::TypeOfFuel]]",
          CODE_NETEX_2_COMPATIBILITY_7,
          "NeTEx 2 compatibility - EuroClass position in VehicleType",
          "EuroClass must come before ReversingDirection, SelfPropelled and TypeOfFuel in VehicleType from NeTEx 1.15 onwards, including 2.0",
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
      )
      .withRule(new ValidateDuplicatedOperatingDayCalendarDate());
  }
}
