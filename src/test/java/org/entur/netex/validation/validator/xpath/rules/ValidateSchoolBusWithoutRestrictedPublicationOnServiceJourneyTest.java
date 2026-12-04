package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.sf.saxon.s9api.XdmNode;
import net.sf.saxon.s9api.streams.Steps;
import org.entur.netex.validation.test.xpath.support.TestValidationContextBuilder;
import org.entur.netex.validation.test.xpath.support.XPathTestSupport;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ValidateSchoolBusWithoutRestrictedPublicationOnServiceJourneyTest {

  private static final String NETEX_1_VERSION = "1.16:NO-NeTEx-networktimetable:1.5";

  private static final String NETEX_DOCUMENT =
    """
    <PublicationDelivery xmlns="http://www.netex.org.uk/netex" ${VERSION}>
      <dataObjects>
        <CompositeFrame version="1" id="TST:CompositeFrame:1">
          <frames>
            <ServiceFrame version="1" id="TST:ServiceFrame:1">
              <lines>
                <${LINE_ELEMENT} version="1" id="TST:${LINE_ELEMENT}:1" ${LINE_PUBLICATION}>
                  <TransportMode>bus</TransportMode>
                  ${LINE_TRANSPORT_SUBMODE}
                </${LINE_ELEMENT}>
              </lines>
            </ServiceFrame>
            <TimetableFrame version="1" id="TST:TimetableFrame:1">
              <vehicleJourneys>
                ${SERVICE_JOURNEYS}
              </vehicleJourneys>
            </TimetableFrame>
          </frames>
        </CompositeFrame>
      </dataObjects>
    </PublicationDelivery>
    """;

  private final ValidateSchoolBusWithoutRestrictedPublicationOnServiceJourney rule =
    new ValidateSchoolBusWithoutRestrictedPublicationOnServiceJourney();

  @ParameterizedTest(
    name = "publication={0}, line submode={1}, service journey submode={2} -> {3} issue(s)"
  )
  @CsvSource(
    {
      // not a school bus
      ",localBus,,0",
      ",schoolAndPublicServiceBus,,0",
      ",,,0",
      "restricted,localBus,,0",
      // school bus inherited from the Line
      ",schoolBus,,1",
      "public,schoolBus,,1",
      "restricted,schoolBus,,0",
      "private,schoolBus,,0",
      "confidential,schoolBus,,0",
      "authorised,schoolBus,,0",
      "test,schoolBus,,0",
      // submode overridden on the ServiceJourney
      ",localBus,schoolBus,1",
      ",schoolAndPublicServiceBus,schoolBus,1",
      "restricted,localBus,schoolBus,0",
      ",schoolBus,schoolAndPublicServiceBus,0",
      ",schoolBus,localBus,0",
      ",schoolBus,RAIL,0",
      // ServiceJourney overriding the TransportMode without TransportSubmode: falls back to the Line
      ",schoolBus,NONE,1",
    }
  )
  void testSchoolBusPublication(
    String publication,
    String lineSubmode,
    String serviceJourneySubmode,
    int expectedIssues
  ) {
    String serviceJourney = serviceJourney(
      "TST:ServiceJourney:1",
      publication,
      serviceJourneySubmode
    );
    List<ValidationIssue> validationIssues = validate(
      document(NETEX_1_VERSION, "Line", null, lineSubmode, serviceJourney)
    );

    assertEquals(expectedIssues, validationIssues.size());
    assertTrue(validationIssues.stream().allMatch(issue -> issue.rule() == rule.rule()));
  }

  @Test
  void testSchoolBusOnFlexibleLine() {
    List<ValidationIssue> validationIssues = validate(
      document(
        NETEX_1_VERSION,
        "FlexibleLine",
        null,
        "schoolBus",
        serviceJourney("TST:ServiceJourney:1", null, null)
      )
    );

    assertEquals(1, validationIssues.size());
  }

  @Test
  void testRestrictedPublicationOnLineIsIgnored() {
    List<ValidationIssue> validationIssues = validate(
      document(
        NETEX_1_VERSION,
        "Line",
        "restricted",
        "schoolBus",
        serviceJourney("TST:ServiceJourney:1", null, null)
      )
    );

    assertEquals(1, validationIssues.size());
  }

  @Test
  void testOneIssuePerPublicSchoolBusServiceJourney() {
    String serviceJourneys =
      serviceJourney("TST:ServiceJourney:1", null, null) +
      serviceJourney("TST:ServiceJourney:2", "restricted", null) +
      serviceJourney("TST:ServiceJourney:3", "public", null) +
      serviceJourney("TST:ServiceJourney:4", null, "schoolAndPublicServiceBus");

    List<ValidationIssue> validationIssues = validate(
      document(NETEX_1_VERSION, "Line", null, "schoolBus", serviceJourneys)
    );

    assertEquals(
      List.of("TST:ServiceJourney:1", "TST:ServiceJourney:3"),
      validationIssues.stream().map(issue -> issue.dataLocation().getObjectId()).toList()
    );
  }

  @ParameterizedTest(name = "version={0}")
  @ValueSource(strings = { "2.0:NO-NeTEx-networktimetable:2.0", "2.0" })
  void testNotAppliedOnNetex2(String version) {
    List<ValidationIssue> validationIssues = validate(
      document(
        version,
        "Line",
        null,
        "schoolBus",
        serviceJourney("TST:ServiceJourney:1", null, null)
      )
    );

    assertTrue(validationIssues.isEmpty());
  }

  @Test
  void testAppliedWhenVersionIsMissing() {
    List<ValidationIssue> validationIssues = validate(
      document(
        null,
        "Line",
        null,
        "schoolBus",
        serviceJourney("TST:ServiceJourney:1", null, null)
      )
    );

    assertEquals(1, validationIssues.size());
  }

  private List<ValidationIssue> validate(String document) {
    XdmNode root = XPathTestSupport.parseDocument(document);
    XdmNode timetableFrame = root.select(Steps.descendant("TimetableFrame")).asNode();
    XPathRuleValidationContext context = TestValidationContextBuilder
      .ofDocument(timetableFrame)
      .build();
    return rule.validate(context);
  }

  private static String document(
    String version,
    String lineElement,
    String linePublication,
    String lineSubmode,
    String serviceJourneys
  ) {
    return NETEX_DOCUMENT
      .replace("${VERSION}", version == null ? "" : "version=\"" + version + "\"")
      .replace("${LINE_ELEMENT}", lineElement)
      .replace("${LINE_PUBLICATION}", publicationAttribute(linePublication))
      .replace("${LINE_TRANSPORT_SUBMODE}", busSubmode(lineSubmode))
      .replace("${SERVICE_JOURNEYS}", serviceJourneys);
  }

  /**
   * @param submode the overridden bus submode, NONE to override only the TransportMode,
   *                RAIL to override with a rail submode, or null not to override the transport
   *                mode.
   */
  private static String serviceJourney(String id, String publication, String submode) {
    String transportMode;
    if (submode == null) {
      transportMode = "";
    } else if ("NONE".equals(submode)) {
      transportMode = "<TransportMode>bus</TransportMode>";
    } else if ("RAIL".equals(submode)) {
      transportMode =
        "<TransportMode>rail</TransportMode>" +
        "<TransportSubmode><RailSubmode>local</RailSubmode></TransportSubmode>";
    } else {
      transportMode = "<TransportMode>bus</TransportMode>" + busSubmode(submode);
    }
    return (
      "<ServiceJourney version=\"1\" id=\"" +
      id +
      "\" " +
      publicationAttribute(publication) +
      ">" +
      transportMode +
      "</ServiceJourney>"
    );
  }

  private static String publicationAttribute(String publication) {
    return publication == null ? "" : "publication=\"" + publication + "\"";
  }

  private static String busSubmode(String submode) {
    return submode == null
      ? ""
      : "<TransportSubmode><BusSubmode>" + submode + "</BusSubmode></TransportSubmode>";
  }
}
