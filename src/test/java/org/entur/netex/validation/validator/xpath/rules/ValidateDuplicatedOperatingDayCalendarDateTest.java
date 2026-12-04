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

class ValidateDuplicatedOperatingDayCalendarDateTest {

  private static final String NETEX_FRAGMENT =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.16:NO-NeTEx-networktimetable:1.5">
  <dataObjects>
    <CompositeFrame version="1" id="ENT:CompositeFrame:1">
      <frames>
        <ServiceCalendarFrame id="ENT:ServiceCalendarFrame:1" version="1">
${SERVICE_CALENDAR_FRAME_1}
        </ServiceCalendarFrame>
        <ServiceCalendarFrame id="ENT:ServiceCalendarFrame:2" version="1">
${SERVICE_CALENDAR_FRAME_2}
        </ServiceCalendarFrame>
      </frames>
    </CompositeFrame>
  </dataObjects>
</PublicationDelivery>
""";

  private final ValidateDuplicatedOperatingDayCalendarDate rule =
    new ValidateDuplicatedOperatingDayCalendarDate();

  private String fragment;

  @Test
  void twoOperatingDaysWithSameDateAndVersionGiveOneWarningOnTheSecond() {
    List<ValidationIssue> validationIssues = validate(
      operatingDays(
        operatingDay("ENT:OperatingDay:1", "1", "2024-01-01"),
        operatingDay("ENT:OperatingDay:2", "1", "2024-01-01")
      )
    );

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals("NETEX_2_COMPATIBILITY_9", validationIssue.rule().code());
    assertEquals(
      "NeTEx 2 compatibility - Duplicate OperatingDay date",
      validationIssue.rule().name()
    );
    assertEquals(Severity.WARNING, validationIssue.rule().severity());
    assertEquals(
      "OperatingDay ENT:OperatingDay:2 has the same CalendarDate (2024-01-01) and version as another OperatingDay in the file, which NeTEx 2.0 rejects",
      validationIssue.message()
    );
    assertEquals("ENT:OperatingDay:2", validationIssue.dataLocation().getObjectId());
    assertEquals(
      lineOf("id=\"ENT:OperatingDay:2\""),
      validationIssue.dataLocation().getLineNumber()
    );
  }

  @Test
  void threeOperatingDaysWithSameDateAndVersionGiveTwoWarnings() {
    List<ValidationIssue> validationIssues = validate(
      operatingDays(
        operatingDay("ENT:OperatingDay:1", "1", "2024-01-01"),
        operatingDay("ENT:OperatingDay:2", "1", "2024-01-01"),
        operatingDay("ENT:OperatingDay:3", "1", "2024-01-01")
      )
    );

    assertEquals(
      List.of("ENT:OperatingDay:2", "ENT:OperatingDay:3"),
      objectIds(validationIssues)
    );
  }

  @Test
  void sameDateWithDifferentVersionsGivesNoWarning() {
    assertTrue(
      validate(
        operatingDays(
          operatingDay("ENT:OperatingDay:1", "1", "2024-01-01"),
          operatingDay("ENT:OperatingDay:2", "2", "2024-01-01")
        )
      )
        .isEmpty()
    );
  }

  @Test
  void distinctDatesGiveNoWarning() {
    assertTrue(
      validate(
        operatingDays(
          operatingDay("ENT:OperatingDay:1", "1", "2024-01-01"),
          operatingDay("ENT:OperatingDay:2", "1", "2024-01-02")
        )
      )
        .isEmpty()
    );
  }

  @Test
  void eachRepeatedOperatingDayGivesOneWarningInDocumentOrder() {
    List<ValidationIssue> validationIssues = validate(
      operatingDays(
        operatingDay("ENT:OperatingDay:1", "1", "2024-01-01"),
        operatingDay("ENT:OperatingDay:2", "1", "2024-01-02"),
        operatingDay("ENT:OperatingDay:3", "1", "2024-01-02"),
        operatingDay("ENT:OperatingDay:4", "1", "2024-01-01"),
        operatingDay("ENT:OperatingDay:5", "1", "2024-01-01"),
        operatingDay("ENT:OperatingDay:6", "1", "2024-01-03")
      )
    );

    assertEquals(
      List.of("ENT:OperatingDay:3", "ENT:OperatingDay:4", "ENT:OperatingDay:5"),
      objectIds(validationIssues)
    );
    assertEquals(
      List.of("2024-01-02", "2024-01-01", "2024-01-01"),
      validationIssues.stream().map(issue -> issue.arguments()[1]).toList()
    );
  }

  @Test
  void duplicatesAcrossServiceCalendarFramesOfTheSameFileGiveOneWarning() {
    List<ValidationIssue> validationIssues = validate(
      operatingDays(operatingDay("ENT:OperatingDay:1", "1", "2024-01-01")),
      operatingDays(operatingDay("ENT:OperatingDay:2", "1", "2024-01-01"))
    );

    assertEquals(List.of("ENT:OperatingDay:2"), objectIds(validationIssues));
  }

  /**
   * NeTEx 2.0 checks only ServiceCalendarFrame/operatingDays.
   */
  @Test
  void duplicatesInServiceCalendarAreIgnored() {
    assertTrue(
      validate(
        lines(
          "          <ServiceCalendar id=\"ENT:ServiceCalendar:1\" version=\"1\">",
          operatingDays(
            operatingDay("ENT:OperatingDay:1", "1", "2024-01-01"),
            operatingDay("ENT:OperatingDay:2", "1", "2024-01-01")
          ),
          "          </ServiceCalendar>"
        )
      )
        .isEmpty()
    );
  }

  @Test
  void duplicateInServiceCalendarAndInServiceCalendarFrameIsIgnored() {
    assertTrue(
      validate(
        lines(
          "          <ServiceCalendar id=\"ENT:ServiceCalendar:1\" version=\"1\">",
          operatingDays(operatingDay("ENT:OperatingDay:1", "1", "2024-01-01")),
          "          </ServiceCalendar>",
          operatingDays(operatingDay("ENT:OperatingDay:2", "1", "2024-01-01"))
        )
      )
        .isEmpty()
    );
  }

  /**
   * As in xsd:unique, an OperatingDay without version is not part of the check. This is defensive
   * only: the version is mandatory on OperatingDay in a schema-valid file.
   */
  @Test
  void operatingDaysWithoutVersionAreIgnored() {
    assertTrue(
      validate(
        operatingDays(
          "            <OperatingDay id=\"ENT:OperatingDay:1\"><CalendarDate>2024-01-01</CalendarDate></OperatingDay>",
          "            <OperatingDay id=\"ENT:OperatingDay:2\"><CalendarDate>2024-01-01</CalendarDate></OperatingDay>"
        )
      )
        .isEmpty()
    );
  }

  /**
   * Defensive only: the CalendarDate is mandatory on OperatingDay in a schema-valid file.
   */
  @Test
  void operatingDaysWithoutCalendarDateAreIgnored() {
    assertTrue(
      validate(
        operatingDays(
          "            <OperatingDay id=\"ENT:OperatingDay:1\" version=\"1\"/>",
          "            <OperatingDay id=\"ENT:OperatingDay:2\" version=\"1\"/>"
        )
      )
        .isEmpty()
    );
  }

  @Test
  void calendarDatesAreComparedAfterTrimmingWhitespace() {
    List<ValidationIssue> validationIssues = validate(
      operatingDays(
        operatingDay("ENT:OperatingDay:1", "1", "2024-01-01"),
        operatingDay("ENT:OperatingDay:2", "1", " 2024-01-01 ")
      )
    );

    assertEquals(1, validationIssues.size());
    assertEquals("2024-01-01", validationIssues.get(0).arguments()[1]);
  }

  @Test
  void operatingDayWithoutIdIsReportedAsNotAvailable() {
    List<ValidationIssue> validationIssues = validate(
      operatingDays(
        operatingDay("ENT:OperatingDay:1", "1", "2024-01-01"),
        "            <OperatingDay version=\"1\"><CalendarDate>2024-01-01</CalendarDate></OperatingDay>"
      )
    );

    assertEquals(1, validationIssues.size());
    assertEquals("(N/A)", validationIssues.get(0).dataLocation().getObjectId());
    assertEquals("(N/A)", validationIssues.get(0).arguments()[0]);
  }

  private List<ValidationIssue> validate(String serviceCalendarFrame1) {
    return validate(serviceCalendarFrame1, "");
  }

  private List<ValidationIssue> validate(
    String serviceCalendarFrame1,
    String serviceCalendarFrame2
  ) {
    fragment =
      NETEX_FRAGMENT
        .replace("${SERVICE_CALENDAR_FRAME_1}", serviceCalendarFrame1)
        .replace("${SERVICE_CALENDAR_FRAME_2}", serviceCalendarFrame2);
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

  private static List<String> objectIds(List<ValidationIssue> validationIssues) {
    return validationIssues
      .stream()
      .map(issue -> issue.dataLocation().getObjectId())
      .toList();
  }

  private static String operatingDays(String... operatingDays) {
    return lines(
      "          <operatingDays>",
      lines(operatingDays),
      "          </operatingDays>"
    );
  }

  private static String operatingDay(String id, String version, String calendarDate) {
    return (
      "            <OperatingDay id=\"" +
      id +
      "\" version=\"" +
      version +
      "\"><CalendarDate>" +
      calendarDate +
      "</CalendarDate></OperatingDay>"
    );
  }

  private static String lines(String... lines) {
    return Stream.of(lines).collect(Collectors.joining("\n"));
  }
}
