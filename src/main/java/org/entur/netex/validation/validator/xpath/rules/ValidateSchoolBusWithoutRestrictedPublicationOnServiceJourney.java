package org.entur.netex.validation.validator.xpath.rules;

import org.entur.netex.validation.validator.Severity;

/**
 * Validate that a ServiceJourney with transport submode schoolBus is not published to the general
 * public.
 * <p>
 * According to the Nordic NeTEx Profile, the submode schoolBus is reserved for school routes that
 * are not open to the general public, while schoolAndPublicServiceBus must be used for school
 * routes that the general public may also travel on. A closed school route is hidden from open data
 * and journey planners with publication="restricted" on the ServiceJourney (a publication attribute
 * on the Line is ignored downstream).
 * A schoolBus ServiceJourney that is public (no publication attribute or publication="public") is
 * therefore suspicious: it most likely should use the submode schoolAndPublicServiceBus.
 * This is the converse of {@link ValidateRestrictedPublicationOnServiceJourney}.
 * <p>
 * The transport submode is read on the ServiceJourney if it overrides it, otherwise on the Line or
 * FlexibleLine of the file.
 * <p>
 * The publication attribute does not exist in NeTEx 2.0, so the rule is not applied to NeTEx 2.x
 * documents: a closed school route cannot be marked as restricted there. Note that
 * publication="restricted" is reported as a NeTEx 2.0 compatibility warning
 * ({@link org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory#CODE_NETEX_2_COMPATIBILITY_3})
 * on NeTEx 1.x documents.
 */
public class ValidateSchoolBusWithoutRestrictedPublicationOnServiceJourney
  extends ValidateNotExist {

  public static final String CODE_SERVICE_JOURNEY_19 = "SERVICE_JOURNEY_19";

  /*
   * Hardcoded instead of using PublicationEnumeration and BusSubmodeEnumeration, so that the rule
   * does not depend on the NeTEx 1.x model: the NeTEx 2.0 model removes PublicationEnumeration and
   * moves BusSubmodeEnumeration to another package.
   */
  private static final String PUBLICATION_PUBLIC = "public";
  private static final String SCHOOL_BUS = "schoolBus";
  private static final String SCHOOL_AND_PUBLIC_SERVICE_BUS = "schoolAndPublicServiceBus";

  /**
   * The NeTEx version and the Line transport submode are evaluated once per document, not once per
   * ServiceJourney.
   */
  private static final String XPATH =
    "if (starts-with(/PublicationDelivery/@version, '2')) then () else " +
    "let $lineTransportSubmode := " +
    "//ServiceFrame/lines/*[self::Line or self::FlexibleLine]/TransportSubmode " +
    "return vehicleJourneys/ServiceJourney[" +
    "(not(@publication) or @publication = '" +
    PUBLICATION_PUBLIC +
    "') and (if (TransportSubmode) then TransportSubmode else $lineTransportSubmode)" +
    "/BusSubmode = '" +
    SCHOOL_BUS +
    "']";

  public ValidateSchoolBusWithoutRestrictedPublicationOnServiceJourney() {
    super(
      XPATH,
      CODE_SERVICE_JOURNEY_19,
      "ServiceJourney school bus without restricted publication",
      "ServiceJourney with transport submode " +
      SCHOOL_BUS +
      " is not marked publication=\"restricted\" and will be published to the general public. " +
      "Use the transport submode " +
      SCHOOL_AND_PUBLIC_SERVICE_BUS +
      " if the service is open to the general public, " +
      "otherwise set publication=\"restricted\" on the ServiceJourney",
      Severity.WARNING
    );
  }
}
