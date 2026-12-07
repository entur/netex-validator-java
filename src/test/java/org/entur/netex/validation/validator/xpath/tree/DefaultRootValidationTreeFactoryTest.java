package org.entur.netex.validation.validator.xpath.tree;

import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_1;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_2;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_3;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_4;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_5;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_6;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_7;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_8;
import static org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_9;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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
      "EuroClass must come before ReversingDirection, SelfPropelled and TypeOfFuel in VehicleType from NeTEx 1.15 onwards, including 2.0",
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
  void testEuroClassAfterTypeOfFuel() {
    List<ValidationIssue> validationIssues = validateVehicleTypes(
      """
      <VehicleType id="ENT:VehicleType:1" version="1">
        <Name>Bus</Name>
        <Description>Bus</Description>
        <PrivateCode>1</PrivateCode>
        <TypeOfFuel>diesel</TypeOfFuel>
        <EuroClass>Euro 6</EuroClass>
        <LowFloor>true</LowFloor>
        <HasLiftOrRamp>false</HasLiftOrRamp>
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
  void testEuroClassBeforeTypeOfFuel() {
    List<ValidationIssue> validationIssues = validateVehicleTypes(
      """
      <VehicleType id="ENT:VehicleType:1" version="1">
        <PrivateCode>1</PrivateCode>
        <EuroClass>Euro 6</EuroClass>
        <TypeOfFuel>diesel</TypeOfFuel>
      </VehicleType>
      """
    );

    assertTrue(validationIssues.isEmpty());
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

  private static final String NETEX_FRAGMENT_OPERATING_DAYS =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.16:NO-NeTEx-networktimetable:1.5">
    <dataObjects>
        <CompositeFrame version="1" id="ENT:CompositeFrame:1">
            <frames>
              <ServiceCalendarFrame id="ENT:ServiceCalendarFrame:1" version="1">
                <operatingDays>
                  <OperatingDay id="ENT:OperatingDay:1" version="1"><CalendarDate>2024-01-01</CalendarDate></OperatingDay>
                  <OperatingDay id="ENT:OperatingDay:2" version="1"><CalendarDate>${DATE_2}</CalendarDate></OperatingDay>
                </operatingDays>
              </ServiceCalendarFrame>
            </frames>
        </CompositeFrame>
    </dataObjects>
</PublicationDelivery>
        """;

  @Test
  void testDuplicatedOperatingDayDate() {
    List<ValidationIssue> validationIssues = validateOperatingDays("2024-01-01");
    assertEquals(1, validationIssues.size());
    assertEquals(CODE_NETEX_2_COMPATIBILITY_9, validationIssues.get(0).rule().code());
    assertEquals(
      "ENT:OperatingDay:2",
      validationIssues.get(0).dataLocation().getObjectId()
    );
  }

  @Test
  void testDistinctOperatingDayDates() {
    assertTrue(validateOperatingDays("2024-01-02").isEmpty());
  }

  private static List<ValidationIssue> validateOperatingDays(String date2) {
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(NETEX_FRAGMENT_OPERATING_DAYS.replace("${DATE_2}", date2))
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_9);
  }

  private static final String NETEX_FRAGMENT_PUBLICATION =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.15:NO-NeTEx-networktimetable:1.5">
  <dataObjects>
    <CompositeFrame version="1" id="ENT:CompositeFrame:1">
      <frames>
        <ServiceFrame id="ENT:ServiceFrame:1" version="1">
          <lines>
            <Line id="ENT:Line:1" version="1"${LINE_PUBLICATION}/>
          </lines>
        </ServiceFrame>
        <TimetableFrame id="ENT:TimetableFrame:1" version="1">
          <vehicleJourneys>
            <ServiceJourney id="ENT:ServiceJourney:1" version="1"${SERVICE_JOURNEY_1_PUBLICATION}/>
            <ServiceJourney id="ENT:ServiceJourney:2" version="1"${SERVICE_JOURNEY_2_PUBLICATION}/>
          </vehicleJourneys>
        </TimetableFrame>
      </frames>
    </CompositeFrame>
  </dataObjects>
</PublicationDelivery>
""";

  private static final String PUBLIC = " publication=\"public\"";
  private static final String RESTRICTED = " publication=\"restricted\"";

  @Test
  void testNoPublicationAttribute() {
    assertTrue(validatePublicationAttribute(publicationFragment("", "", "")).isEmpty());
  }

  @Test
  void testPublicationAttribute() {
    String netexFragment = publicationFragment("", PUBLIC, "");
    List<ValidationIssue> validationIssues = validatePublicationAttribute(netexFragment);

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals(CODE_NETEX_2_COMPATIBILITY_3, validationIssue.rule().code());
    assertEquals(Severity.WARNING, validationIssue.rule().severity());
    assertEquals(
      "Publication attribute, which NeTEx 2.0 does not define",
      validationIssue.message()
    );
    // the issue is located at the element that carries the attribute
    assertEquals("ENT:ServiceJourney:1", validationIssue.dataLocation().getObjectId());
    assertEquals(
      lineOf(netexFragment, "ENT:ServiceJourney:1\""),
      validationIssue.dataLocation().getLineNumber()
    );
  }

  @Test
  void testPublicationAttributeOnEachElement() {
    String netexFragment = publicationFragment(PUBLIC, PUBLIC, RESTRICTED);
    List<ValidationIssue> validationIssues = validatePublicationAttribute(netexFragment);

    assertEquals(
      List.of("ENT:Line:1", "ENT:ServiceJourney:1", "ENT:ServiceJourney:2"),
      validationIssues.stream().map(issue -> issue.dataLocation().getObjectId()).toList()
    );
    assertEquals(
      List.of(
        lineOf(netexFragment, "ENT:Line:1\""),
        lineOf(netexFragment, "ENT:ServiceJourney:1\""),
        lineOf(netexFragment, "ENT:ServiceJourney:2\"")
      ),
      validationIssues
        .stream()
        .map(issue -> issue.dataLocation().getLineNumber())
        .toList()
    );
  }

  /**
   * publication="restricted" is still needed in NeTEx 1.x (SERVICE_JOURNEY_18), but it is not
   * defined in NeTEx 2.0 either.
   */
  @Test
  void testRestrictedPublicationAttribute() {
    List<ValidationIssue> validationIssues = validatePublicationAttribute(
      publicationFragment("", "", RESTRICTED)
    );

    assertEquals(1, validationIssues.size());
    assertEquals(
      "ENT:ServiceJourney:2",
      validationIssues.get(0).dataLocation().getObjectId()
    );
  }

  @Test
  void testPublicationAttributeOnElementWithoutId() {
    List<ValidationIssue> validationIssues = validatePublicationAttribute(
      publicationFragment("", "", "")
        .replace("<lines>", "<lines>\n            <Line version=\"1\"" + PUBLIC + "/>")
    );

    assertEquals(1, validationIssues.size());
    assertEquals("(N/A)", validationIssues.get(0).dataLocation().getObjectId());
  }

  private static List<ValidationIssue> validatePublicationAttribute(
    String netexFragment
  ) {
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(netexFragment)
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_3);
  }

  private static String publicationFragment(
    String linePublication,
    String serviceJourney1Publication,
    String serviceJourney2Publication
  ) {
    return NETEX_FRAGMENT_PUBLICATION
      .replace("${LINE_PUBLICATION}", linePublication)
      .replace("${SERVICE_JOURNEY_1_PUBLICATION}", serviceJourney1Publication)
      .replace("${SERVICE_JOURNEY_2_PUBLICATION}", serviceJourney2Publication);
  }

  /**
   * 1-based number of the first line that contains the given text.
   */
  private static int lineOf(String netexFragment, String text) {
    List<String> lines = netexFragment.lines().toList();
    for (int i = 0; i < lines.size(); i++) {
      if (lines.get(i).contains(text)) {
        return i + 1;
      }
    }
    throw new IllegalArgumentException(text + " not found");
  }

  @Test
  void testDataSourceRefOutsideTheFile() {
    List<ValidationIssue> validationIssues = validateDataSourceRef("");
    assertEquals(1, validationIssues.size());
    assertEquals(CODE_NETEX_2_COMPATIBILITY_4, validationIssues.get(0).rule().code());
  }

  @Test
  void testDataSourceRefInTheFile() {
    assertTrue(
      validateDataSourceRef(
        """
        <ResourceFrame id="ENT:ResourceFrame:1" version="1">
          <dataSources>
            <DataSource id="ENT:DataSource:1" version="1"/>
          </dataSources>
        </ResourceFrame>
        """
      )
        .isEmpty()
    );
  }

  private static List<ValidationIssue> validateDataSourceRef(String resourceFrame) {
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    String netexFragment = NETEX_FRAGMENT_VALID.replace(
      "<frames>",
      """
      <FrameDefaults>
        <DefaultDataSourceRef ref="ENT:DataSource:1"/>
      </FrameDefaults>
      <frames>
      """ +
      resourceFrame
    );
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(netexFragment)
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_4);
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

  private static final String NETEX_FRAGMENT_ASSIGNMENTS =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.16:NO-NeTEx-networktimetable:1.5">
    <dataObjects>
        <CompositeFrame version="1" id="ENT:CompositeFrame:1">
            <frames>
              <ServiceFrame id="ENT:ServiceFrame:1" version="1">
                <stopAssignments>
                  <PassengerStopAssignment id="ENT:PassengerStopAssignment:1" version="1" order="${ORDER_1}"/>
                  <PassengerStopAssignment id="ENT:PassengerStopAssignment:2" version="1" order="${ORDER_2}"/>
                </stopAssignments>
                <noticeAssignments>
                  <NoticeAssignment id="ENT:NoticeAssignment:1" version="1" order="${ORDER_3}"/>
                </noticeAssignments>
              </ServiceFrame>
              <ServiceCalendarFrame id="ENT:ServiceCalendarFrame:1" version="1">
                <dayTypeAssignments>
                  <DayTypeAssignment id="ENT:DayTypeAssignment:1" version="1" order="${ORDER_4}"/>
                  <DayTypeAssignment id="ENT:DayTypeAssignment:2" version="1"/>
                </dayTypeAssignments>
              </ServiceCalendarFrame>
            </frames>
        </CompositeFrame>
    </dataObjects>
</PublicationDelivery>
        """;

  @Test
  void testAssignmentOrderLowerThanOneReportedForEachElement() {
    List<ValidationIssue> validationIssues = validateAssignmentOrder("1", "0", "-1", "0");

    assertEquals(3, validationIssues.size());
    assertEquals(
      List.of(
        "ENT:PassengerStopAssignment:2",
        "ENT:NoticeAssignment:1",
        "ENT:DayTypeAssignment:1"
      ),
      validationIssues
        .stream()
        .map(validationIssue -> validationIssue.dataLocation().getObjectId())
        .toList()
    );
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals(CODE_NETEX_2_COMPATIBILITY_1, validationIssue.rule().code());
    assertEquals(Severity.WARNING, validationIssue.rule().severity());
    assertEquals(
      "Order attribute lower than 1, which NeTEx 2.0 rejects",
      validationIssue.message()
    );
  }

  @ParameterizedTest
  @ValueSource(strings = { "0", "-5" })
  void testSingleAssignmentOrderLowerThanOne(String order) {
    List<ValidationIssue> validationIssues = validateAssignmentOrder(
      "1",
      "2",
      "3",
      order
    );

    assertEquals(1, validationIssues.size());
    assertEquals(
      "ENT:DayTypeAssignment:1",
      validationIssues.get(0).dataLocation().getObjectId()
    );
  }

  @Test
  void testAssignmentOrderGreaterThanOrEqualToOne() {
    List<ValidationIssue> validationIssues = validateAssignmentOrder("1", "2", "1", "10");
    assertTrue(validationIssues.isEmpty());
  }

  private static final String NETEX_FRAGMENT_ORDERED_ELEMENT =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.16:NO-NeTEx-networktimetable:1.5">
    <dataObjects>
        <CompositeFrame version="1" id="ENT:CompositeFrame:1">
            <frames>
              <ServiceFrame id="ENT:ServiceFrame:1" version="1">
                <${ELEMENT} order="${ORDER}"/>
              </ServiceFrame>
            </frames>
        </CompositeFrame>
    </dataObjects>
</PublicationDelivery>
        """;

  /**
   * Elements other than assignments whose order becomes an xsd:positiveInteger in NeTEx 2.0.
   */
  @ParameterizedTest
  @ValueSource(
    strings = {
      "AlternativeName",
      "AlternativeText",
      "JourneyPart",
      "PointOnLinkRef",
      "VehicleQuayAlignment",
    }
  )
  void testNonAssignmentOrderLowerThanOne(String element) {
    List<ValidationIssue> validationIssues = validateOrderedElement(element, "0");

    assertEquals(1, validationIssues.size());
    assertEquals(CODE_NETEX_2_COMPATIBILITY_1, validationIssues.get(0).rule().code());
  }

  /**
   * Elements whose order is not an xsd:positiveInteger in NeTEx 2.0.
   */
  @ParameterizedTest
  @ValueSource(strings = { "Via", "PathInstruction", "RechargingStep" })
  void testOrderLowerThanOneIgnoredWhenAllowedInNetex2(String element) {
    assertTrue(validateOrderedElement(element, "0").isEmpty());
  }

  @Test
  void testNonAssignmentOrderGreaterThanOrEqualToOne() {
    assertTrue(validateOrderedElement("AlternativeName", "1").isEmpty());
  }

  private static List<ValidationIssue> validateOrderedElement(
    String element,
    String order
  ) {
    String fragment = NETEX_FRAGMENT_ORDERED_ELEMENT
      .replace("${ELEMENT}", element)
      .replace("${ORDER}", order);
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(fragment)
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_1);
  }

  private static List<ValidationIssue> validateAssignmentOrder(
    String order1,
    String order2,
    String order3,
    String order4
  ) {
    String fragment = NETEX_FRAGMENT_ASSIGNMENTS
      .replace("${ORDER_1}", order1)
      .replace("${ORDER_2}", order2)
      .replace("${ORDER_3}", order3)
      .replace("${ORDER_4}", order4);
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(fragment)
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_1);
  }

  private static final String NETEX_FRAGMENT_VEHICLES =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.16:NO-NeTEx-networktimetable:1.5">
    <dataObjects>
        <CompositeFrame version="1" id="ENT:CompositeFrame:1">
            <frames>
              <ResourceFrame id="ENT:ResourceFrame:1" version="1">
                <vehicles>
${VEHICLES}
                </vehicles>
              </ResourceFrame>
            </frames>
        </CompositeFrame>
    </dataObjects>
</PublicationDelivery>
        """;

  @Test
  void testTrainElementInVehicles() {
    List<ValidationIssue> validationIssues = validateVehicles(
      """
      <TrainElement id="ENT:TrainElement:1" version="1"/>
      """
    );

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals(CODE_NETEX_2_COMPATIBILITY_6, validationIssue.rule().code());
    assertEquals(Severity.WARNING, validationIssue.rule().severity());
    assertEquals(
      "TrainElement is declared in ResourceFrame/vehicles. NeTEx 2.0 accepts only Vehicle there; TrainElement belongs in ResourceFrame/trainElementTypes",
      validationIssue.message()
    );
    assertEquals("ENT:TrainElement:1", validationIssue.dataLocation().getObjectId());
  }

  @Test
  void testOneIssuePerTrainElementInVehicles() {
    List<ValidationIssue> validationIssues = validateVehicles(
      """
      <TrainElement id="ENT:TrainElement:1" version="1"/>
      <Vehicle id="ENT:Vehicle:1" version="1"/>
      <TrainElement id="ENT:TrainElement:2" version="1"/>
      """
    );

    assertEquals(
      List.of("ENT:TrainElement:1", "ENT:TrainElement:2"),
      validationIssues
        .stream()
        .map(validationIssue -> validationIssue.dataLocation().getObjectId())
        .toList()
    );
  }

  @Test
  void testVehicleInVehicles() {
    List<ValidationIssue> validationIssues = validateVehicles(
      """
      <Vehicle id="ENT:Vehicle:1" version="1"/>
      """
    );

    assertTrue(validationIssues.isEmpty());
  }

  @Test
  void testTrainElementInTrainElementTypes() {
    String fragment = NETEX_FRAGMENT_VEHICLES
      .replace("${VEHICLES}", "<Vehicle id=\"ENT:Vehicle:1\" version=\"1\"/>")
      .replace(
        "</vehicles>",
        """
        </vehicles>
        <trainElementTypes>
          <TrainElement id="ENT:TrainElement:1" version="1"/>
        </trainElementTypes>
        """
      );

    assertTrue(validateFragment(fragment).isEmpty());
  }

  private static List<ValidationIssue> validateVehicles(String vehicles) {
    return validateFragment(NETEX_FRAGMENT_VEHICLES.replace("${VEHICLES}", vehicles));
  }

  private static List<ValidationIssue> validateFragment(String fragment) {
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(fragment)
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_6);
  }

  @Test
  void testUnresolvedDataSourceRefAttribute() {
    List<ValidationIssue> validationIssues = validateDataSourceRefAttribute("");
    assertEquals(1, validationIssues.size());
    assertEquals(CODE_NETEX_2_COMPATIBILITY_5, validationIssues.get(0).rule().code());
  }

  @Test
  void testResolvedDataSourceRefAttribute() {
    assertTrue(
      validateDataSourceRefAttribute(
        """
        <ResourceFrame id="ENT:ResourceFrame:1" version="1">
          <dataSources>
            <DataSource id="ENT:DataSource:1" version="1"/>
          </dataSources>
        </ResourceFrame>
        """
      )
        .isEmpty()
    );
  }

  private static List<ValidationIssue> validateDataSourceRefAttribute(
    String resourceFrame
  ) {
    ValidationTree validationTree = new DefaultRootValidationTreeFactory()
      .builder()
      .build();
    String netexFragment = NETEX_FRAGMENT_VALID
      .replace(
        "<Line id=\"ENT:Line:2_1\" version=\"2223\">",
        "<Line id=\"ENT:Line:2_1\" version=\"2223\" dataSourceRef=\"ENT:DataSource:1\">"
      )
      .replace("<frames>", "<frames>" + resourceFrame);
    XPathRuleValidationContext xpathValidationContext = TestValidationContextBuilder
      .ofNetexFragment(netexFragment)
      .build();
    return validationTree.validate(xpathValidationContext, CODE_NETEX_2_COMPATIBILITY_5);
  }
}
