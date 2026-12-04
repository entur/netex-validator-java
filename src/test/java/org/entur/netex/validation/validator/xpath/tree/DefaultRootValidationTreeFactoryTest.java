package org.entur.netex.validation.validator.xpath.tree;

import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_2;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_3;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_7;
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

  private static final String NETEX_FRAGMENT_VEHICLE_TYPES_IN_COMPOSITE_FRAME =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.14:NO-NeTEx-networktimetable:1.5">
    <dataObjects>
        <CompositeFrame version="1" id="ENT:CompositeFrame:1">
            <frames>
              <ResourceFrame id="ENT:ResourceFrame:1" version="1">
                <vehicleTypes>
${VEHICLE_TYPES}
                </vehicleTypes>
              </ResourceFrame>
            </frames>
        </CompositeFrame>
    </dataObjects>
</PublicationDelivery>
        """;

  @Test
  void testEuroClassAfterSelfPropelled() {
    List<ValidationIssue> validationIssues = validateVehicleTypes(
      """
      <VehicleType id="ENT:VehicleType:1" version="1">
        <SelfPropelled>true</SelfPropelled>
        <EuroClass>euro6</EuroClass>
      </VehicleType>
      """
    );

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals(CODE_NETEX_2_COMPATIBILITY_7, validationIssue.rule().code());
    assertEquals(Severity.WARNING, validationIssue.rule().severity());
    assertEquals("ENT:VehicleType:1", validationIssue.dataLocation().getObjectId());
    assertEquals(
      "EuroClass must come before ReversingDirection and SelfPropelled in VehicleType from NeTEx 1.15 onwards, including 2.0",
      validationIssue.message()
    );
  }

  @Test
  void testEuroClassAfterReversingDirection() {
    List<ValidationIssue> validationIssues = validateVehicleTypes(
      """
      <VehicleType id="ENT:VehicleType:1" version="1">
        <ReversingDirection>none</ReversingDirection>
        <EuroClass>euro6</EuroClass>
      </VehicleType>
      """
    );

    assertEquals(1, validationIssues.size());
    assertEquals(
      "ENT:VehicleType:1",
      validationIssues.get(0).dataLocation().getObjectId()
    );
  }

  @Test
  void testEuroClassBeforeReversingDirectionAndSelfPropelled() {
    List<ValidationIssue> validationIssues = validateVehicleTypes(
      """
      <VehicleType id="ENT:VehicleType:1" version="1">
        <EuroClass>euro6</EuroClass>
        <ReversingDirection>none</ReversingDirection>
        <SelfPropelled>true</SelfPropelled>
      </VehicleType>
      """
    );

    assertTrue(validationIssues.isEmpty());
  }

  @Test
  void testVehicleTypeWithoutEuroClass() {
    List<ValidationIssue> validationIssues = validateVehicleTypes(
      """
      <VehicleType id="ENT:VehicleType:1" version="1">
        <ReversingDirection>none</ReversingDirection>
        <SelfPropelled>true</SelfPropelled>
      </VehicleType>
      """
    );

    assertTrue(validationIssues.isEmpty());
  }

  @Test
  void testOneIssuePerVehicleType() {
    List<ValidationIssue> validationIssues = validateVehicleTypes(
      """
      <VehicleType id="ENT:VehicleType:1" version="1">
        <SelfPropelled>true</SelfPropelled>
        <EuroClass>euro6</EuroClass>
      </VehicleType>
      <VehicleType id="ENT:VehicleType:2" version="1">
        <EuroClass>euro6</EuroClass>
        <SelfPropelled>true</SelfPropelled>
      </VehicleType>
      <VehicleType id="ENT:VehicleType:3" version="1">
        <ReversingDirection>none</ReversingDirection>
        <EuroClass>euro6</EuroClass>
      </VehicleType>
      """
    );

    assertEquals(
      List.of("ENT:VehicleType:1", "ENT:VehicleType:3"),
      validationIssues
        .stream()
        .map(validationIssue -> validationIssue.dataLocation().getObjectId())
        .toList()
    );
  }

  private static List<ValidationIssue> validateVehicleTypes(String vehicleTypes) {
    String fragment = NETEX_FRAGMENT_VEHICLE_TYPES_IN_COMPOSITE_FRAME.replace(
      "${VEHICLE_TYPES}",
      vehicleTypes
    );
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(fragment)
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_7);
  }

  private static final String NETEX_FRAGMENT_DUPLICATED_ID_AND_VERSION =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.16:NO-NeTEx-networktimetable:1.5">
    <dataObjects>
        <CompositeFrame version="1" id="ENT:CompositeFrame:1">
            <frames>
              <ServiceCalendarFrame id="ENT:ServiceCalendarFrame:1" version="1">
                <dayTypeAssignments>
                  <DayTypeAssignment id="ENT:DayTypeAssignment:1" version="1" order="1"/>
                  <DayTypeAssignment id="ENT:DayTypeAssignment:${ID_2}" version="1" order="2"/>
                </dayTypeAssignments>
              </ServiceCalendarFrame>
            </frames>
        </CompositeFrame>
    </dataObjects>
</PublicationDelivery>
        """;

  @Test
  void testDuplicatedIdAndVersionInOrderedElements() {
    List<ValidationIssue> validationIssues = validateDuplicatedIdAndVersion("1");
    assertEquals(1, validationIssues.size());
    assertEquals(CODE_NETEX_2_COMPATIBILITY_2, validationIssues.get(0).rule().code());
  }

  @Test
  void testDistinctIdsInOrderedElements() {
    assertTrue(validateDuplicatedIdAndVersion("2").isEmpty());
  }

  private static List<ValidationIssue> validateDuplicatedIdAndVersion(String id2) {
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(NETEX_FRAGMENT_DUPLICATED_ID_AND_VERSION.replace("${ID_2}", id2))
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_2);
  }

  @Test
  void testPublicationAttribute() {
    List<ValidationIssue> validationIssues = validatePublicationAttribute(
      " publication=\"public\""
    );
    assertEquals(1, validationIssues.size());
    assertEquals(CODE_NETEX_2_COMPATIBILITY_3, validationIssues.get(0).rule().code());
  }

  @Test
  void testNoPublicationAttribute() {
    assertTrue(validatePublicationAttribute("").isEmpty());
  }

  private static List<ValidationIssue> validatePublicationAttribute(
    String publicationAttribute
  ) {
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(
        NETEX_FRAGMENT_VALID.replace(
          "<Line id=\"ENT:Line:2_1\" version=\"2223\"",
          "<Line id=\"ENT:Line:2_1\" version=\"2223\"" + publicationAttribute
        )
      )
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_3);
  }
}
