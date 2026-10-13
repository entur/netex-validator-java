package org.entur.netex.validation.validator.jaxb.support;

import jakarta.xml.bind.JAXBElement;
import org.entur.netex2.model.DatedServiceJourney;
import org.entur.netex2.model.VehicleJourneyRefStructure;
import org.jspecify.annotations.Nullable;

public class DatedServiceJourneyUtils {

  private DatedServiceJourneyUtils() {}

  /**
   * Return the NeTEx id of the original DatedServiceJourney of a given DatedServiceJourney.
   */
  @Nullable
  public static String originalDatedServiceJourneyRef(
    DatedServiceJourney datedServiceJourney
  ) {
    if (datedServiceJourney.getReplacedJourneys() == null) {
      return null;
    }
    return datedServiceJourney
      .getReplacedJourneys()
      .getDatedVehicleJourneyRefOrNormalDatedVehicleJourneyRef()
      .stream()
      .map(JAXBElement::getValue)
      .map(VehicleJourneyRefStructure::getRef)
      .findFirst()
      .orElse(null);
  }
}
