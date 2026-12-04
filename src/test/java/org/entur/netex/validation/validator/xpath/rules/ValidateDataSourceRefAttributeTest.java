package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.xml.parsers.DocumentBuilderFactory;
import org.entur.netex.validation.test.xpath.support.TestValidationContextBuilder;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

class ValidateDataSourceRefAttributeTest {

  private static final String NETEX_FRAGMENT =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.15:NO-NeTEx-networktimetable:1.5">
  <dataObjects>
    <CompositeFrame version="1" id="ENT:CompositeFrame:1">
      <frames>
        <ResourceFrame id="ENT:ResourceFrame:1" version="1">
          <dataSources>
            ${DATA_SOURCE}
          </dataSources>
        </ResourceFrame>
        <ServiceFrame id="ENT:ServiceFrame:1" version="1">
          <lines>
            <Line id="ENT:Line:1" version="1" ${LINE_DATA_SOURCE_REF}>
            </Line>
          </lines>
        </ServiceFrame>
        <TimetableFrame id="ENT:TimetableFrame:1" version="1">
          <vehicleJourneys>
            <ServiceJourney id="ENT:ServiceJourney:1" version="1" ${SERVICE_JOURNEY_1_DATA_SOURCE_REF}>
              <passingTimes>
                <TimetabledPassingTime id="ENT:TimetabledPassingTime:1" version="1" ${PASSING_TIME_DATA_SOURCE_REF}>
                </TimetabledPassingTime>
              </passingTimes>
            </ServiceJourney>
            <ServiceJourney id="ENT:ServiceJourney:2" version="1" ${SERVICE_JOURNEY_2_DATA_SOURCE_REF}>
            </ServiceJourney>
          </vehicleJourneys>
        </TimetableFrame>
      </frames>
    </CompositeFrame>
  </dataObjects>
</PublicationDelivery>
""";

  private static final String DATA_SOURCE =
    "<DataSource id=\"ENT:DataSource:1\" version=\"1\"/>";
  private static final String NETEX_2_XSD = "xsd/2.0/NeTEx_publication.xsd";
  private static final String XSD_NAMESPACE = "http://www.w3.org/2001/XMLSchema";

  private static final String RESOLVED = "dataSourceRef=\"ENT:DataSource:1\"";
  private static final String UNRESOLVED = "dataSourceRef=\"GA:R26/-1\"";

  private final ValidateDataSourceRefAttribute rule =
    new ValidateDataSourceRefAttribute();

  @Test
  void noDataSourceRefGivesNoWarning() {
    assertTrue(validate(netexFragment(DATA_SOURCE, "", "", "", "")).isEmpty());
  }

  @Test
  void unresolvedDataSourceRefGivesOneWarning() {
    List<ValidationIssue> validationIssues = validate(
      netexFragment("", UNRESOLVED, "", "", "")
    );

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals("NETEX_2_COMPATIBILITY_5", validationIssue.rule().code());
    assertEquals(
      "NeTEx 2 compatibility - Unresolvable dataSourceRef attribute",
      validationIssue.rule().name()
    );
    assertEquals(Severity.WARNING, validationIssue.rule().severity());
    assertEquals(
      "dataSourceRef GA:R26/-1 on Line does not match any DataSource in the file, which NeTEx 2.0 rejects",
      validationIssue.message()
    );
    assertEquals("ENT:Line:1", validationIssue.dataLocation().getObjectId());
    assertEquals(
      lineOf(NETEX_FRAGMENT, "<Line "),
      validationIssue.dataLocation().getLineNumber()
    );
  }

  @Test
  void threeUnresolvedDataSourceRefsGiveThreeWarnings() {
    List<ValidationIssue> validationIssues = validate(
      netexFragment(DATA_SOURCE, UNRESOLVED, UNRESOLVED, "", UNRESOLVED)
    );

    assertEquals(3, validationIssues.size());
    assertEquals(
      List.of("ENT:Line:1", "ENT:ServiceJourney:1", "ENT:ServiceJourney:2"),
      validationIssues.stream().map(issue -> issue.dataLocation().getObjectId()).toList()
    );
    assertEquals(
      List.of("GA:R26/-1", "ServiceJourney"),
      Arrays.asList(validationIssues.get(2).arguments())
    );
  }

  @Test
  void resolvedDataSourceRefsGiveNoWarning() {
    assertTrue(
      validate(netexFragment(DATA_SOURCE, RESOLVED, RESOLVED, RESOLVED, RESOLVED))
        .isEmpty()
    );
  }

  @Test
  void onlyUnresolvedDataSourceRefsAreReported() {
    List<ValidationIssue> validationIssues = validate(
      netexFragment(DATA_SOURCE, RESOLVED, UNRESOLVED, "", RESOLVED)
    );

    assertEquals(1, validationIssues.size());
    assertEquals(
      "ENT:ServiceJourney:1",
      validationIssues.get(0).dataLocation().getObjectId()
    );
  }

  /**
   * The id of the DataSource must match exactly: NeTEx 2.0 does not trim the value.
   */
  @Test
  void dataSourceRefWithSurroundingWhitespaceGivesOneWarning() {
    List<ValidationIssue> validationIssues = validate(
      netexFragment(DATA_SOURCE, "dataSourceRef=\" ENT:DataSource:1\"", "", "", "")
    );

    assertEquals(1, validationIssues.size());
  }

  /**
   * TimetabledPassingTime is not selected by the keyref DataSourceRef_AnyKeyRef, NeTEx 2.0 does not
   * check its dataSourceRef attribute.
   */
  @Test
  void unresolvedDataSourceRefOutsideTheKeyrefSelectorGivesNoWarning() {
    assertTrue(validate(netexFragment("", "", "", UNRESOLVED, "")).isEmpty());
  }

  /**
   * The keyref selects elements in the NeTEx namespace only.
   */
  @Test
  void unresolvedDataSourceRefOnElementOutsideTheNetexNamespaceGivesNoWarning() {
    String netexFragment = NETEX_FRAGMENT.replace(
      "</Line>",
      "<Extensions><ext:Line xmlns:ext=\"urn:test\" " +
      UNRESOLVED +
      "/></Extensions></Line>"
    );
    assertTrue(validate(netexFragment(netexFragment, "", "", "", "", "")).isEmpty());
  }

  @Test
  void emptyDataSourceRefGivesOneWarning() {
    assertEquals(
      1,
      validate(netexFragment(DATA_SOURCE, "dataSourceRef=\"\"", "", "", "")).size()
    );
  }

  /**
   * ValidBetween is selected by the keyref and has no id: the issue is located at the element, with
   * no object id.
   */
  @Test
  void unresolvedDataSourceRefOnElementWithoutIdGivesOneWarning() {
    String netexFragment = NETEX_FRAGMENT.replace(
      "<CompositeFrame version=\"1\" id=\"ENT:CompositeFrame:1\">",
      "<CompositeFrame version=\"1\" id=\"ENT:CompositeFrame:1\">" +
      "<ValidBetween " +
      UNRESOLVED +
      "><FromDate>2026-01-01T00:00:00</FromDate></ValidBetween>"
    );
    List<ValidationIssue> validationIssues = validate(
      netexFragment(netexFragment, "", "", "", "", "")
    );

    assertEquals(1, validationIssues.size());
    assertEquals("(N/A)", validationIssues.get(0).dataLocation().getObjectId());
    assertEquals(
      List.of("GA:R26/-1", "ValidBetween"),
      Arrays.asList(validationIssues.get(0).arguments())
    );
  }

  /**
   * NeTEx 2.0 checks the dataSourceRef attribute of a DataSource with the keyref
   * DataSourceRef_AnyVersionedKeyRef, against the id and the version of the DataSources.
   */
  @Test
  void dataSourceReferringToDataSourceWithSameVersionGivesNoWarning() {
    assertTrue(
      validate(
        netexFragment(
          DATA_SOURCE +
          "<DataSource id=\"ENT:DataSource:2\" version=\"1\" dataSourceRef=\"ENT:DataSource:1\"/>",
          "",
          "",
          "",
          ""
        )
      )
        .isEmpty()
    );
  }

  @Test
  void dataSourceReferringToDataSourceWithAnotherVersionGivesOneWarning() {
    List<ValidationIssue> validationIssues = validate(
      netexFragment(
        DATA_SOURCE +
        "<DataSource id=\"ENT:DataSource:2\" version=\"2\" dataSourceRef=\"ENT:DataSource:1\"/>",
        "",
        "",
        "",
        ""
      )
    );

    assertEquals(1, validationIssues.size());
    assertEquals(
      "ENT:DataSource:2",
      validationIssues.get(0).dataLocation().getObjectId()
    );
    assertEquals(
      "dataSourceRef ENT:DataSource:1 version 2 on DataSource does not match any DataSource in the file, which NeTEx 2.0 rejects",
      validationIssues.get(0).message()
    );
  }

  @Test
  void dataSourceReferringToUnknownDataSourceGivesOneWarning() {
    assertEquals(
      1,
      validate(
        netexFragment(
          "<DataSource id=\"ENT:DataSource:2\" version=\"1\" " + UNRESOLVED + "/>",
          "",
          "",
          "",
          ""
        )
      )
        .size()
    );
  }

  /**
   * The XSD does not check a keyref whose field is absent.
   */
  @Test
  void dataSourceWithoutVersionGivesNoWarning() {
    assertTrue(
      validate(
        netexFragment(
          "<DataSource id=\"ENT:DataSource:2\" " + UNRESOLVED + "/>",
          "",
          "",
          "",
          ""
        )
      )
        .isEmpty()
    );
  }

  @Test
  void keyrefSelectorIsLoaded() {
    Set<String> keyrefSelector = ValidateDataSourceRefAttribute.KEYREF_SELECTOR;
    assertEquals(458, keyrefSelector.size());
    assertTrue(
      keyrefSelector.containsAll(Set.of("Line", "ServiceJourney", "ValidBetween"))
    );
    assertFalse(keyrefSelector.contains("TimetabledPassingTime"));
    // DataSource is checked by another keyref, DataSourceRef_AnyVersionedKeyRef
    assertFalse(keyrefSelector.contains("DataSource"));
  }

  /**
   * The list of element names in the resource file is the selector of the keyref
   * DataSourceRef_AnyKeyRef in the NeTEx 2.0 XSD. The published netex-java-model 2.0.x does not
   * ship the NeTEx 2.0 XSD: the test is skipped until it is on the classpath.
   */
  @Test
  void keyrefSelectorMatchesTheNetex2Xsd() throws Exception {
    assumeTrue(
      ValidateDataSourceRefAttributeTest.class.getClassLoader()
        .getResource(NETEX_2_XSD) !=
      null,
      NETEX_2_XSD + " is not on the classpath"
    );
    assertEquals(
      keyrefSelectorInNetex2Xsd(),
      ValidateDataSourceRefAttribute.KEYREF_SELECTOR
    );
  }

  private static Set<String> keyrefSelectorInNetex2Xsd() throws Exception {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setNamespaceAware(true);
    Document xsd;
    try (InputStream inputStream = getResource(NETEX_2_XSD)) {
      xsd = factory.newDocumentBuilder().parse(inputStream);
    }
    NodeList keyrefs = xsd.getElementsByTagNameNS(XSD_NAMESPACE, "keyref");
    for (int i = 0; i < keyrefs.getLength(); i++) {
      Element keyref = (Element) keyrefs.item(i);
      if ("DataSourceRef_AnyKeyRef".equals(keyref.getAttribute("name"))) {
        Element selector = (Element) keyref
          .getElementsByTagNameNS(XSD_NAMESPACE, "selector")
          .item(0);
        return Arrays
          .stream(selector.getAttribute("xpath").split("\\|"))
          .map(String::strip)
          .map(path -> {
            assertTrue(path.startsWith(".//netex:"), path);
            return path.substring(".//netex:".length());
          })
          .collect(Collectors.toSet());
      }
    }
    throw new IllegalStateException("keyref DataSourceRef_AnyKeyRef not found");
  }

  private static InputStream getResource(String name) {
    InputStream inputStream =
      ValidateDataSourceRefAttributeTest.class.getClassLoader().getResourceAsStream(name);
    assertNotNull(inputStream, name);
    return inputStream;
  }

  private List<ValidationIssue> validate(String netexFragment) {
    return rule.validate(
      TestValidationContextBuilder.ofNetexFragment(netexFragment).build()
    );
  }

  private static String netexFragment(
    String dataSource,
    String lineDataSourceRef,
    String serviceJourney1DataSourceRef,
    String passingTimeDataSourceRef,
    String serviceJourney2DataSourceRef
  ) {
    return netexFragment(
      NETEX_FRAGMENT,
      dataSource,
      lineDataSourceRef,
      serviceJourney1DataSourceRef,
      passingTimeDataSourceRef,
      serviceJourney2DataSourceRef
    );
  }

  private static String netexFragment(
    String template,
    String dataSource,
    String lineDataSourceRef,
    String serviceJourney1DataSourceRef,
    String passingTimeDataSourceRef,
    String serviceJourney2DataSourceRef
  ) {
    return template
      .replace("${DATA_SOURCE}", dataSource)
      .replace("${LINE_DATA_SOURCE_REF}", lineDataSourceRef)
      .replace("${SERVICE_JOURNEY_1_DATA_SOURCE_REF}", serviceJourney1DataSourceRef)
      .replace("${PASSING_TIME_DATA_SOURCE_REF}", passingTimeDataSourceRef)
      .replace("${SERVICE_JOURNEY_2_DATA_SOURCE_REF}", serviceJourney2DataSourceRef);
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
}
