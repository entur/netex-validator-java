package org.entur.netex.validation.validator.xpath;

import static org.entur.netex.validation.validator.ValidatorTestUtil.validateXPath;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.sf.saxon.s9api.XdmNode;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.schema.NetexSchemaValidationContext;
import org.entur.netex.validation.validator.schema.NetexSchemaValidator;
import org.entur.netex.validation.validator.xpath.tree.DefaultRootValidationTreeFactory;
import org.entur.netex.validation.validator.xpath.tree.PublicationDeliveryValidationTreeFactory;
import org.entur.netex.validation.xml.NetexXMLParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class XPathRuleValidatorTest {

  private static final String TEST_DATASET_AUTHORITY_VALIDATION_FILE_NAME =
    "rb_flb-aggregated-netex.zip";
  private static final String TEST_DATASET_DAY_TYPE_NOT_ASSIGNED =
    "rb_flb-aggregated-netex-daytype-not-assigned.zip";

  private static final String TEST_DATASET_COLOUR_VALID_CODING_FILE_NAME =
    "test-colour-valid-coding.zip";
  private static final String TEST_DATASET_COLOUR_INVALID_CODING_LENGTH_FILE_NAME =
    "test-colour-invalid-coding-length.zip";
  private static final String TEST_DATASET_COLOUR_INVALID_CODING_VALUE_FILE_NAME =
    "test-colour-invalid-coding-value.zip";
  private static final String TEST_DSJ_MULTIPLE_REFERENCE_TO_SAME_DSJ =
    "test-multiple-references-to-same-dsj.zip";
  private static final String TEST_NON_NUMERIC_NETEX_VERSION =
    "rb_flb-aggregated-netex-non-numeric-version.zip";

  private static final String TEST_FLEXIBLE_LINE_VALID =
    "rb_bra-flexible-lines-valid-passing-times.zip";
  private static final String TEST_FLEXIBLE_LINE_MISSING_DEPARTURE_AND_ARRIVAL_TIMES =
    "rb_bra-flexible-lines-invalid-missing-departure-and-arrival-times.zip";
  private static final String TEST_FLEXIBLE_LINE_MISSING_EARLIEST_DEPARTURE_TIME =
    "rb_bra-flexible-lines-missing-departure-time.zip";

  private static final String TEST_FLEXIBLE_LINE_MISSING_NOTICE_REF =
    "rb_bra-flexible-lines-missing-notice-ref.zip";

  private static final String TEST_FLEXIBLE_LINE_MISSING_NOTICED_OBJECT_REF =
    "rb_bra-flexible-lines-missing-noticed-object-ref.zip";

  private static final String TEST_FLEXIBLE_LINE_MISSING_LAST_ARRIVAL_TIME =
    "rb_bra-flexible-lines-missing-last-arrival-time.zip";
  private static final String TEST_LINE_MISSING_DEPARTURE_AND_ARRIVAL_TIMES =
    "rb_flb-aggregated-netex-missing-departure-and-arrival-times.zip";

  private static final String TEST_LINE_MISSING_DEPARTURE_TIME =
    "rb_flb-aggregated-netex-missing-departure-time.zip";

  private static final String TEST_LINE_MISSING_LAST_ARRIVAL_TIME =
    "rb_flb-aggregated-netex-missing-last-arrival-time.zip";

  private static final String TEST_SHARED_DATA_FILE_NAME = "_FLB_shared_data.xml";
  private static final String TEST_SHARED_DATA = "/demo/" + TEST_SHARED_DATA_FILE_NAME;

  private final XPathRuleValidator xPathRuleValidator = new XPathRuleValidator(
    new PublicationDeliveryValidationTreeFactory()
  );
  private final NetexXMLParser netexXMLParser = new NetexXMLParser();

  @Test
  void testDayTypeAllAssigned() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_DATASET_AUTHORITY_VALIDATION_FILE_NAME);
    List<ValidationIssue> validationIssues = validateXPath(
      "FLB",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertTrue(
      validationIssues
        .stream()
        .noneMatch(validationIssue ->
          validationIssue.rule().code().equals("SERVICE_CALENDAR_1")
        )
    );
  }

  @Test
  void testDayTypeNotAssigned() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_DATASET_DAY_TYPE_NOT_ASSIGNED);
    List<ValidationIssue> validationIssues = validateXPath(
      "FLB",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue ->
          validationIssue.rule().code().equals("SERVICE_CALENDAR_1")
        )
    );
  }

  @Test
  void testValidColourCoding() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_DATASET_COLOUR_VALID_CODING_FILE_NAME);
    List<ValidationIssue> validationIssues = validateXPath(
      "ENT",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertTrue(
      validationIssues
        .stream()
        .noneMatch(validationIssue -> validationIssue.rule().code().equals("LINE_8"))
    );
    Assertions.assertTrue(
      validationIssues
        .stream()
        .noneMatch(validationIssue -> validationIssue.rule().code().equals("LINE_9"))
    );
  }

  @Test
  void testInvalidColourCodingLength() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_DATASET_COLOUR_INVALID_CODING_LENGTH_FILE_NAME);
    List<ValidationIssue> validationIssues = validateXPath(
      "ENT",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue -> validationIssue.rule().code().equals("LINE_8"))
    );
    Assertions.assertTrue(
      validationIssues
        .stream()
        .noneMatch(validationIssue -> validationIssue.rule().code().equals("LINE_9"))
    );
  }

  @Test
  void testInvalidColourCodingValue() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_DATASET_COLOUR_INVALID_CODING_VALUE_FILE_NAME);
    List<ValidationIssue> validationIssues = validateXPath(
      "ENT",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue -> validationIssue.rule().code().equals("LINE_9"))
    );
    Assertions.assertTrue(
      validationIssues
        .stream()
        .noneMatch(validationIssue -> validationIssue.rule().code().equals("LINE_8"))
    );
  }

  @Test
  void testDatedServiceJourneyMultipleReferenceToTheSameDatedServiceJourney()
    throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_DSJ_MULTIPLE_REFERENCE_TO_SAME_DSJ);
    List<ValidationIssue> validationIssues = validateXPath(
      "ENT",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue ->
          validationIssue.rule().code().equals("DATED_SERVICE_JOURNEY_5")
        )
    );
  }

  @Test
  void testNonNumericNetexVersion() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_NON_NUMERIC_NETEX_VERSION);
    List<ValidationIssue> validationIssues = validateXPath(
      "FLB",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue ->
          validationIssue
            .rule()
            .code()
            .equals(DefaultRootValidationTreeFactory.CODE_VERSION_NON_NUMERIC)
        )
    );
  }

  @Test
  void testValidFlexibleLine() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_FLEXIBLE_LINE_VALID);
    List<ValidationIssue> validationIssues = validateXPath(
      "BRA",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .noneMatch(validationIssue -> validationIssue.rule().severity() == Severity.ERROR)
    );
  }

  @Test
  void testInvalidFlexibleLineMissingDepartureAndArrivalTime() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_FLEXIBLE_LINE_MISSING_DEPARTURE_AND_ARRIVAL_TIMES);
    List<ValidationIssue> validationIssues = validateXPath(
      "BRA",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue ->
          validationIssue.rule().code().equals("SERVICE_JOURNEY_4")
        )
    );
  }

  @Test
  void testInvalidFlexibleLineMissingDepartureTime() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_FLEXIBLE_LINE_MISSING_EARLIEST_DEPARTURE_TIME);
    List<ValidationIssue> validationIssues = validateXPath(
      "BRA",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue ->
          validationIssue.rule().code().equals("SERVICE_JOURNEY_5")
        )
    );
  }

  @Test
  void testInvalidFlexibleLineMissingLastArrivalTime() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_FLEXIBLE_LINE_MISSING_LAST_ARRIVAL_TIME);
    List<ValidationIssue> validationIssues = validateXPath(
      "BRA",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue ->
          validationIssue.rule().code().equals("SERVICE_JOURNEY_6")
        )
    );
  }

  @Test
  void testInvalidLineMissingDepartureAndArrivalTime() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_LINE_MISSING_DEPARTURE_AND_ARRIVAL_TIMES);
    List<ValidationIssue> validationIssues = validateXPath(
      "FLB",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationReportEntry ->
          validationReportEntry.rule().code().equals("SERVICE_JOURNEY_4")
        )
    );
  }

  @Test
  void testInValidLineMissingDepartureTime() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_LINE_MISSING_DEPARTURE_TIME);
    List<ValidationIssue> validationIssues = validateXPath(
      "FLB",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationReportEntry ->
          validationReportEntry.rule().code().equals("SERVICE_JOURNEY_5")
        )
    );
  }

  @Test
  void testInValidLineMissingLastArrivalTime() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_LINE_MISSING_LAST_ARRIVAL_TIME);
    List<ValidationIssue> validationIssues = validateXPath(
      "FLB",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue ->
          validationIssue.rule().code().equals("SERVICE_JOURNEY_6")
        )
    );
  }

  @Test
  void testMissingNoticedObjectRef() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_FLEXIBLE_LINE_MISSING_NOTICED_OBJECT_REF);
    List<ValidationIssue> validationIssues = validateXPath(
      "BRA",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue -> validationIssue.rule().code().equals("NOTICE_6"))
    );
  }

  @Test
  void testMissingNoticeRef() throws IOException {
    InputStream testDatasetAsStream = getClass()
      .getResourceAsStream('/' + TEST_FLEXIBLE_LINE_MISSING_NOTICE_REF);
    List<ValidationIssue> validationIssues = validateXPath(
      "BRA",
      xPathRuleValidator,
      netexXMLParser,
      testDatasetAsStream
    );
    Assertions.assertFalse(validationIssues.isEmpty());
    Assertions.assertTrue(
      validationIssues
        .stream()
        .anyMatch(validationIssue -> validationIssue.rule().code().equals("NOTICE_7"))
    );
  }

  /**
   * A NeTEx 1.16 file where two DayTypeAssignments share the same id and version with different
   * orders is valid against the 1.16 XSD, but gives a NeTEx 2 compatibility warning.
   */
  @ParameterizedTest(name = "second DayTypeAssignment id={0} -> {1} issue(s)")
  @CsvSource({ "FLB:DayTypeAssignment:118-1,0", "FLB:DayTypeAssignment:117-1,1" })
  void testNetex2CompatibilityDuplicatedIdAndVersionInOrderedElements(
    String secondAssignmentId,
    int expectedIssues
  ) throws IOException {
    String content;
    try (InputStream inputStream = getClass().getResourceAsStream(TEST_SHARED_DATA)) {
      Assertions.assertNotNull(inputStream);
      content =
        new String(inputStream.readAllBytes(), StandardCharsets.UTF_8)
          .replace(
            "version=\"1.13:NO-NeTEx-networktimetable",
            "version=\"1.16:NO-NeTEx-networktimetable"
          )
          .replace(
            "<DayTypeAssignment order=\"2\" version=\"1\" id=\"FLB:DayTypeAssignment:118-1\"",
            "<DayTypeAssignment order=\"2\" version=\"1\" id=\"" +
            secondAssignmentId +
            "\""
          );
    }
    // make sure the replacements applied to the test file
    Assertions.assertTrue(content.contains("version=\"1.16:NO-NeTEx-networktimetable"));
    Assertions.assertFalse(content.contains("version=\"1.13:NO-NeTEx-networktimetable"));
    Assertions.assertTrue(
      content.contains(
        "<DayTypeAssignment order=\"2\" version=\"1\" id=\"" + secondAssignmentId + "\""
      )
    );
    byte[] contentAsBytes = content.getBytes(StandardCharsets.UTF_8);

    // the file is valid against the NeTEx 1.16 XSD, even with a duplicated id and version
    List<ValidationIssue> schemaValidationIssues = new NetexSchemaValidator(10)
      .validate(
        new NetexSchemaValidationContext(
          TEST_SHARED_DATA_FILE_NAME,
          "FLB",
          contentAsBytes
        )
      );
    Assertions.assertTrue(
      schemaValidationIssues.isEmpty(),
      schemaValidationIssues::toString
    );

    XdmNode document = netexXMLParser.parseByteArrayToXdmNode(contentAsBytes);
    List<ValidationIssue> validationIssues = xPathRuleValidator
      .validate(
        new XPathRuleValidationContext(
          document,
          netexXMLParser,
          "FLB",
          TEST_SHARED_DATA_FILE_NAME
        )
      )
      .stream()
      .filter(validationIssue ->
        validationIssue
          .rule()
          .code()
          .equals(DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_2)
      )
      .toList();
    Assertions.assertEquals(expectedIssues, validationIssues.size());
  }

  /**
   * A NeTEx 1.13 file where an element carries a publication attribute is valid against the 1.13
   * XSD, but gives a NeTEx 2 compatibility warning.
   */
  @ParameterizedTest(name = "publication attribute=\"{0}\"")
  @ValueSource(strings = { "", " publication=\"public\"" })
  void testNetex2CompatibilityPublicationAttribute(String publicationAttribute)
    throws IOException {
    String operator = "<Operator version=\"0\" id=\"FLB:Operator:503\"";
    String content;
    try (InputStream inputStream = getClass().getResourceAsStream(TEST_SHARED_DATA)) {
      Assertions.assertNotNull(inputStream);
      content =
        new String(inputStream.readAllBytes(), StandardCharsets.UTF_8)
          .replace(operator, operator + publicationAttribute);
    }
    // make sure the replacement applied to the test file
    Assertions.assertTrue(content.contains(operator + publicationAttribute));
    byte[] contentAsBytes = content.getBytes(StandardCharsets.UTF_8);

    // the file is valid against the NeTEx 1.13 XSD, even with a publication attribute
    List<ValidationIssue> schemaValidationIssues = new NetexSchemaValidator(10)
      .validate(
        new NetexSchemaValidationContext(
          TEST_SHARED_DATA_FILE_NAME,
          "FLB",
          contentAsBytes
        )
      );
    Assertions.assertTrue(
      schemaValidationIssues.isEmpty(),
      schemaValidationIssues::toString
    );

    XdmNode document = netexXMLParser.parseByteArrayToXdmNode(contentAsBytes);
    List<ValidationIssue> validationIssues = xPathRuleValidator
      .validate(
        new XPathRuleValidationContext(
          document,
          netexXMLParser,
          "FLB",
          TEST_SHARED_DATA_FILE_NAME
        )
      )
      .stream()
      .filter(validationIssue ->
        validationIssue
          .rule()
          .code()
          .equals(DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_3)
      )
      .toList();
    Assertions.assertEquals(
      publicationAttribute.isEmpty() ? 0 : 1,
      validationIssues.size()
    );
  }

  @ParameterizedTest(name = "first DayTypeAssignment order={0} -> {1} issue(s)")
  @CsvSource({ "1,0", "0,1" })
  void testNetex2CompatibilityAssignmentOrder(String order, int expectedIssues)
    throws IOException {
    String content;
    try (InputStream inputStream = getClass().getResourceAsStream(TEST_SHARED_DATA)) {
      Assertions.assertNotNull(inputStream);
      content =
        new String(inputStream.readAllBytes(), StandardCharsets.UTF_8)
          .replace(
            "version=\"1.13:NO-NeTEx-networktimetable",
            "version=\"1.16:NO-NeTEx-networktimetable"
          )
          .replace(
            "<DayTypeAssignment order=\"1\"",
            "<DayTypeAssignment order=\"" + order + "\""
          );
    }
    // make sure the replacements applied to the test file
    Assertions.assertTrue(content.contains("version=\"1.16:NO-NeTEx-networktimetable"));
    Assertions.assertFalse(content.contains("version=\"1.13:NO-NeTEx-networktimetable"));
    Assertions.assertTrue(content.contains("<DayTypeAssignment order=\"" + order + "\""));
    byte[] contentAsBytes = content.getBytes(StandardCharsets.UTF_8);

    // the file is valid against the NeTEx 1.16 XSD, whatever the assignment order
    List<ValidationIssue> schemaValidationIssues = new NetexSchemaValidator(10)
      .validate(
        new NetexSchemaValidationContext(
          TEST_SHARED_DATA_FILE_NAME,
          "FLB",
          contentAsBytes
        )
      );
    Assertions.assertTrue(
      schemaValidationIssues.isEmpty(),
      schemaValidationIssues::toString
    );

    XdmNode document = netexXMLParser.parseByteArrayToXdmNode(contentAsBytes);
    List<ValidationIssue> validationIssues = xPathRuleValidator
      .validate(
        new XPathRuleValidationContext(
          document,
          netexXMLParser,
          "FLB",
          TEST_SHARED_DATA_FILE_NAME
        )
      )
      .stream()
      .filter(validationIssue ->
        validationIssue
          .rule()
          .code()
          .equals(DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_1)
      )
      .toList();
    Assertions.assertEquals(expectedIssues, validationIssues.size());
  }

  /**
   * A NeTEx 1.16 file where two OperatingDays in ServiceCalendarFrame/operatingDays share the same
   * CalendarDate and version is valid against the 1.16 XSD, because the field xpath of the
   * constraint OperatingDay_UniqueCalendarDateInCalendar has no namespace prefix and never matches
   * in 1.16. It gives a NeTEx 2 compatibility warning.
   */
  @ParameterizedTest(name = "second OperatingDay date={0} -> {1} issue(s)")
  @CsvSource({ "2021-10-08,0", "2021-10-07,1" })
  void testNetex2CompatibilityDuplicatedOperatingDayDate(
    String secondCalendarDate,
    int expectedIssues
  ) throws IOException {
    String operatingDays =
      "<operatingDays>" +
      "<OperatingDay version=\"1\" id=\"FLB:OperatingDay:1\"><CalendarDate>2021-10-07</CalendarDate></OperatingDay>" +
      "<OperatingDay version=\"1\" id=\"FLB:OperatingDay:2\"><CalendarDate>" +
      secondCalendarDate +
      "</CalendarDate></OperatingDay>" +
      "</operatingDays>";
    String content;
    try (InputStream inputStream = getClass().getResourceAsStream(TEST_SHARED_DATA)) {
      Assertions.assertNotNull(inputStream);
      content =
        new String(inputStream.readAllBytes(), StandardCharsets.UTF_8)
          .replace(
            "version=\"1.13:NO-NeTEx-networktimetable",
            "version=\"1.16:NO-NeTEx-networktimetable"
          )
          .replace("</dayTypes>", "</dayTypes>" + operatingDays);
    }
    // make sure the replacements applied to the test file
    Assertions.assertTrue(content.contains("version=\"1.16:NO-NeTEx-networktimetable"));
    Assertions.assertFalse(content.contains("version=\"1.13:NO-NeTEx-networktimetable"));
    Assertions.assertTrue(content.contains("</dayTypes>" + operatingDays));
    byte[] contentAsBytes = content.getBytes(StandardCharsets.UTF_8);

    // the file is valid against the NeTEx 1.16 XSD, even with a duplicated CalendarDate and version
    List<ValidationIssue> schemaValidationIssues = new NetexSchemaValidator(10)
      .validate(
        new NetexSchemaValidationContext(
          TEST_SHARED_DATA_FILE_NAME,
          "FLB",
          contentAsBytes
        )
      );
    Assertions.assertTrue(
      schemaValidationIssues.isEmpty(),
      schemaValidationIssues::toString
    );

    XdmNode document = netexXMLParser.parseByteArrayToXdmNode(contentAsBytes);
    List<ValidationIssue> validationIssues = xPathRuleValidator
      .validate(
        new XPathRuleValidationContext(
          document,
          netexXMLParser,
          "FLB",
          TEST_SHARED_DATA_FILE_NAME
        )
      )
      .stream()
      .filter(validationIssue ->
        validationIssue
          .rule()
          .code()
          .equals(DefaultRootValidationTreeFactory.CODE_NETEX_2_COMPATIBILITY_9)
      )
      .toList();
    Assertions.assertEquals(expectedIssues, validationIssues.size());
  }
}
