package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.entur.netex.validation.test.xpath.support.TestValidationContextBuilder;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ValidateDuplicatedIdAndVersionInOrderedElementsTest {

  private static final String NETEX_FRAGMENT =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.16:NO-NeTEx-networktimetable:1.5">
  <dataObjects>
    <CompositeFrame version="1" id="ENT:CompositeFrame:1">
      <frames>
        <ServiceFrame id="ENT:ServiceFrame:1" version="1">
${SERVICE_FRAME}
        </ServiceFrame>
        <ServiceCalendarFrame id="ENT:ServiceCalendarFrame:1" version="1">
${SERVICE_CALENDAR_FRAME}
        </ServiceCalendarFrame>
      </frames>
    </CompositeFrame>
  </dataObjects>
</PublicationDelivery>
""";

  private final ValidateDuplicatedIdAndVersionInOrderedElements rule =
    new ValidateDuplicatedIdAndVersionInOrderedElements();

  @Test
  void sameIdAndVersionWithDifferentOrdersGivesOneWarning() {
    List<ValidationIssue> validationIssues = validate(
      "",
      element("DayTypeAssignment", "ENT:DayTypeAssignment:1", "1", "1"),
      element("DayTypeAssignment", "ENT:DayTypeAssignment:1", "1", "2")
    );

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals("NETEX_2_COMPATIBILITY_2", validationIssue.rule().code());
    assertEquals(Severity.WARNING, validationIssue.rule().severity());
    assertEquals(
      "DayTypeAssignment ENT:DayTypeAssignment:1 reuses an id and version already used in the file, which NeTEx 2.0 rejects even when the order differs",
      validationIssue.message()
    );
    // the issue is located at the element that repeats the id
    assertEquals("ENT:DayTypeAssignment:1", validationIssue.dataLocation().getObjectId());
    assertEquals(lineOf("order=\"2\""), validationIssue.dataLocation().getLineNumber());
  }

  @Test
  void distinctIdsGiveNoWarning() {
    assertTrue(
      validate(
        "",
        element("DayTypeAssignment", "ENT:DayTypeAssignment:1", "1", "1"),
        element("DayTypeAssignment", "ENT:DayTypeAssignment:2", "1", "2")
      )
        .isEmpty()
    );
  }

  @Test
  void sameIdWithDifferentVersionsGivesNoWarning() {
    assertTrue(
      validate(
        "",
        element("DayTypeAssignment", "ENT:DayTypeAssignment:1", "1", "1"),
        element("DayTypeAssignment", "ENT:DayTypeAssignment:1", "2", "2")
      )
        .isEmpty()
    );
  }

  @Test
  void eachRepeatedElementGivesOneWarning() {
    List<ValidationIssue> validationIssues = validate(
      "",
      element("DayTypeAssignment", "ENT:DayTypeAssignment:A", "1", "1"),
      element("DayTypeAssignment", "ENT:DayTypeAssignment:B", "1", "2"),
      element("DayTypeAssignment", "ENT:DayTypeAssignment:B", "1", "3"),
      element("DayTypeAssignment", "ENT:DayTypeAssignment:A", "1", "4"),
      element("DayTypeAssignment", "ENT:DayTypeAssignment:A", "1", "5"),
      element("DayTypeAssignment", "ENT:DayTypeAssignment:C", "1", "6")
    );

    // the first occurrence of each id is not reported, every later one is
    assertEquals(
      List.of(
        "ENT:DayTypeAssignment:B",
        "ENT:DayTypeAssignment:A",
        "ENT:DayTypeAssignment:A"
      ),
      validationIssues.stream().map(issue -> issue.arguments()[1]).toList()
    );
    assertEquals(
      List.of(lineOf("order=\"3\""), lineOf("order=\"4\""), lineOf("order=\"5\"")),
      validationIssues
        .stream()
        .map(issue -> issue.dataLocation().getLineNumber())
        .toList()
    );
  }

  @Test
  void duplicatesInSeveralTypesAreAllReported() {
    List<ValidationIssue> validationIssues = validate(
      lines(
        element("NoticeAssignment", "ENT:NoticeAssignment:1", "1", "1"),
        element("NoticeAssignment", "ENT:NoticeAssignment:1", "1", "2"),
        element(
          "ServiceLinkInJourneyPattern",
          "ENT:ServiceLinkInJourneyPattern:1",
          "1",
          "1"
        ),
        element(
          "ServiceLinkInJourneyPattern",
          "ENT:ServiceLinkInJourneyPattern:1",
          "1",
          "2"
        )
      ),
      element("DayTypeAssignment", "ENT:DayTypeAssignment:1", "1", "1"),
      element("DayTypeAssignment", "ENT:DayTypeAssignment:1", "1", "2")
    );

    assertEquals(
      List.of("NoticeAssignment", "ServiceLinkInJourneyPattern", "DayTypeAssignment"),
      validationIssues.stream().map(issue -> issue.arguments()[0]).toList()
    );
  }

  @Test
  void sameIdAndVersionInDifferentElementTypesGivesNoWarning() {
    assertTrue(
      validate(
        lines(
          element("StopPointInJourneyPattern", "ENT:PointInJourneyPattern:1", "1", "1"),
          element("TimingPointInJourneyPattern", "ENT:PointInJourneyPattern:1", "1", "2")
        ),
        ""
      )
        .isEmpty()
    );
  }

  @Test
  void duplicatesAcrossFramesInTheSameFileGiveOneWarning() {
    // first assignment in the ServiceFrame, second one in the ServiceCalendarFrame
    List<ValidationIssue> validationIssues = validate(
      element("DayTypeAssignment", "ENT:DayTypeAssignment:1", "1", "1"),
      element("DayTypeAssignment", "ENT:DayTypeAssignment:1", "1", "2")
    );

    assertEquals(1, validationIssues.size());
  }

  /**
   * FlexibleStopAssignment has no uniqueness constraint in NeTEx 1.16, so even the same order is
   * accepted there.
   */
  @Test
  void flexibleStopAssignmentWithSameIdVersionAndOrderGivesOneWarning() {
    List<ValidationIssue> validationIssues = validate(
      lines(
        element("FlexibleStopAssignment", "ENT:FlexibleStopAssignment:1", "1", "1"),
        element("FlexibleStopAssignment", "ENT:FlexibleStopAssignment:1", "1", "1")
      ),
      ""
    );

    assertEquals(1, validationIssues.size());
    assertEquals("FlexibleStopAssignment", validationIssues.get(0).arguments()[0]);
  }

  /**
   * A duplicated id is reported, even when the version is missing on both elements.
   * NeTEx 2.0 rejects a missing version on these elements anyway.
   */
  @Test
  void sameIdWithMissingVersionGivesOneWarning() {
    List<ValidationIssue> validationIssues = validate(
      lines(
        "          <FlexibleStopAssignment id=\"ENT:FlexibleStopAssignment:1\" order=\"1\"/>",
        "          <FlexibleStopAssignment id=\"ENT:FlexibleStopAssignment:1\" order=\"2\"/>"
      ),
      ""
    );

    assertEquals(1, validationIssues.size());
  }

  @Test
  void elementsWithoutIdAreIgnored() {
    assertTrue(
      validate(
        lines(
          "          <FlexibleStopAssignment version=\"1\" order=\"1\"/>",
          "          <FlexibleStopAssignment version=\"1\" order=\"2\"/>"
        ),
        ""
      )
        .isEmpty()
    );
  }

  @ParameterizedTest
  @ValueSource(
    strings = {
      "DayTypeAssignment",
      "NoticeAssignment",
      "PassengerStopAssignment",
      "FlexibleStopAssignment",
      "ServiceLinkInJourneyPattern",
      "TimingLinkInJourneyPattern",
      "StopPointInJourneyPattern",
      "TimingPointInJourneyPattern",
      "PointOnRoute",
    }
  )
  void eachOrderedElementTypeIsChecked(String elementName) {
    String id = "ENT:" + elementName + ":1";
    List<ValidationIssue> validationIssues = validate(
      lines(element(elementName, id, "1", "1"), element(elementName, id, "1", "2")),
      ""
    );

    assertEquals(1, validationIssues.size());
    assertEquals(List.of(elementName, id), List.of(validationIssues.get(0).arguments()));
  }

  private String fragment;

  private List<ValidationIssue> validate(
    String serviceFrameContent,
    String... serviceCalendarFrameElements
  ) {
    fragment =
      NETEX_FRAGMENT
        .replace("${SERVICE_FRAME}", serviceFrameContent)
        .replace("${SERVICE_CALENDAR_FRAME}", lines(serviceCalendarFrameElements));
    return rule.validate(TestValidationContextBuilder.ofNetexFragment(fragment).build());
  }

  /**
   * Line number, in the last validated fragment, of the first line containing the given text.
   */
  private Integer lineOf(String text) {
    List<String> fragmentLines = fragment.lines().toList();
    for (int i = 0; i < fragmentLines.size(); i++) {
      if (fragmentLines.get(i).contains(text)) {
        return i + 1;
      }
    }
    throw new IllegalArgumentException(text + " not found in fragment");
  }

  private static String element(
    String elementName,
    String id,
    String version,
    String order
  ) {
    return (
      "          <" +
      elementName +
      " id=\"" +
      id +
      "\" version=\"" +
      version +
      "\" order=\"" +
      order +
      "\"/>"
    );
  }

  private static String lines(String... lines) {
    return Stream.of(lines).collect(Collectors.joining("\n"));
  }
}
