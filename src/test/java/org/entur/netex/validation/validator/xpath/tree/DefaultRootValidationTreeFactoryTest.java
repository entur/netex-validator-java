package org.entur.netex.validation.validator.xpath.tree;

import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_8;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_VERSION_NON_NUMERIC;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.entur.netex.validation.test.xpath.support.TestValidationContextBuilder;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.xpath.ValidationTree;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;
import org.junit.jupiter.api.Test;

class DefaultRootValidationTreeFactoryTest {

  private static final String NETEX_FRAGMENT_INVALID =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" xmlns:ns2="http://www.opengis.net/gml/3.2" xmlns:ns3="http://www.siri.org.uk/siri" version="1.15:NO-NeTEx-networktimetable:1.5">
    <dataObjects>
        <CompositeFrame created="2024-11-28T02:58:39.64" version="1" id="ENT:CompositeFrame:3126575">
            <frames>
              <ServiceFrame id="ENT:ServiceFrame:1" version="2223">
                <lines>
                  <Line id="ENT:Line:2_1" version="XXXX">
                  </Line>
                </lines>
              </ServiceFrame>
            </frames>
        </CompositeFrame>
    </dataObjects>
</PublicationDelivery>
        """;

  private static final String NETEX_FRAGMENT_VALID =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" xmlns:ns2="http://www.opengis.net/gml/3.2" xmlns:ns3="http://www.siri.org.uk/siri" version="1.15:NO-NeTEx-networktimetable:1.5">
    <dataObjects>
        <CompositeFrame created="2024-11-28T02:58:39.64" version="1" id="ENT:CompositeFrame:3126575">
            <frames>
              <ServiceFrame id="ENT:ServiceFrame:1" version="2223">
                <lines>
                  <Line id="ENT:Line:2_1" version="2223">
                  </Line>
                </lines>
              </ServiceFrame>
            </frames>
        </CompositeFrame>
    </dataObjects>
</PublicationDelivery>
        """;

  @Test
  void testNonNumericVersion() {
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(NETEX_FRAGMENT_INVALID)
      .build();
    List<ValidationIssue> validationIssues = validationTree.validate(
      xpathValidationContext,
      CODE_VERSION_NON_NUMERIC
    );
    assertEquals(1, validationIssues.size());
    assertEquals(CODE_VERSION_NON_NUMERIC, validationIssues.get(0).rule().code());
  }

  @Test
  void testNumericVersion() {
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(NETEX_FRAGMENT_VALID)
      .build();
    List<ValidationIssue> validationIssues = validationTree.validate(
      xpathValidationContext,
      CODE_VERSION_NON_NUMERIC
    );
    assertTrue(validationIssues.isEmpty());
  }

  private static final String NETEX_FRAGMENT_PASSENGER_CAPACITIES =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.14:NO-NeTEx-networktimetable:1.5">
    <dataObjects>
        <CompositeFrame version="1" id="ENT:CompositeFrame:1">
            <frames>
              <ResourceFrame id="ENT:ResourceFrame:1" version="1">
                <vehicleTypes>
                  <VehicleType id="ENT:VehicleType:1" version="1">
${PASSENGER_CAPACITIES}
                  </VehicleType>
                </vehicleTypes>
              </ResourceFrame>
            </frames>
        </CompositeFrame>
    </dataObjects>
</PublicationDelivery>
        """;

  @Test
  void testPassengerCapacityWithoutIdAndVersion() {
    List<ValidationIssue> validationIssues = validatePassengerCapacities(
      """
      <PassengerCapacity>
        <TotalCapacity>50</TotalCapacity>
      </PassengerCapacity>
      """
    );

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals(CODE_NETEX_2_COMPATIBILITY_8, validationIssue.rule().code());
    assertEquals(Severity.WARNING, validationIssue.rule().severity());
    assertEquals(
      "PassengerCapacity has no id or no version. NeTEx 2.0 requires both",
      validationIssue.message()
    );
    // the element has no id, so the location falls back to file name and line number
    assertEquals("(N/A)", validationIssue.dataLocation().getObjectId());
  }

  @Test
  void testPassengerCapacityWithoutId() {
    List<ValidationIssue> validationIssues = validatePassengerCapacities(
      """
      <PassengerCapacity version="1">
        <TotalCapacity>50</TotalCapacity>
      </PassengerCapacity>
      """
    );

    assertEquals(1, validationIssues.size());
    assertEquals("(N/A)", validationIssues.get(0).dataLocation().getObjectId());
  }

  @Test
  void testPassengerCapacityWithoutVersion() {
    List<ValidationIssue> validationIssues = validatePassengerCapacities(
      """
      <PassengerCapacity id="ENT:PassengerCapacity:1">
        <TotalCapacity>50</TotalCapacity>
      </PassengerCapacity>
      """
    );

    assertEquals(1, validationIssues.size());
    assertEquals(
      "ENT:PassengerCapacity:1",
      validationIssues.get(0).dataLocation().getObjectId()
    );
  }

  @Test
  void testPassengerCapacityWithIdAndVersion() {
    List<ValidationIssue> validationIssues = validatePassengerCapacities(
      """
      <PassengerCapacity id="ENT:PassengerCapacity:1" version="1">
        <TotalCapacity>50</TotalCapacity>
      </PassengerCapacity>
      """
    );

    assertTrue(validationIssues.isEmpty());
  }

  @Test
  void testOneIssuePerPassengerCapacity() {
    List<ValidationIssue> validationIssues = validatePassengerCapacities(
      """
      <PassengerCapacity id="ENT:PassengerCapacity:1" version="1"/>
      <PassengerCapacity id="ENT:PassengerCapacity:2"/>
      <PassengerCapacity version="1"/>
      """
    );

    assertEquals(
      List.of("ENT:PassengerCapacity:2", "(N/A)"),
      validationIssues
        .stream()
        .map(validationIssue -> validationIssue.dataLocation().getObjectId())
        .toList()
    );
  }

  private static List<ValidationIssue> validatePassengerCapacities(
    String passengerCapacities
  ) {
    String fragment = NETEX_FRAGMENT_PASSENGER_CAPACITIES.replace(
      "${PASSENGER_CAPACITIES}",
      passengerCapacities
    );
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(fragment)
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_8);
  }
}
