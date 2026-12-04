package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.entur.netex.validation.validator.NetexValidatorsRunner;
import org.entur.netex.validation.validator.SimpleValidationEntryFactory;
import org.entur.netex.validation.validator.ValidationReportEntry;
import org.entur.netex.validation.validator.schema.NetexSchemaValidator;
import org.entur.netex.validation.validator.xpath.XPathRuleValidator;
import org.entur.netex.validation.validator.xpath.tree.PublicationDeliveryValidationTreeFactory;
import org.entur.netex.validation.xml.NetexXMLParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Validate a NeTEx 1.13 line file whose elements carry dataSourceRef attributes that match no
 * DataSource. The file is valid against the 1.13 XSD, but NeTEx 2.0 rejects it.
 */
class ValidateDataSourceRefAttributeIntegrationTest {

  private static final String TEST_DATASET = "/rb_flb-aggregated-netex.zip";
  private static final String LINE_FILE_NAME = "FLB_FLB-Line-42_42_Flamsbana.xml";
  private static final String CODESPACE = "FLB";
  private static final String REPORT_ID = "report-id-test";

  private static final String LINE = "<Line version=\"0\" id=\"FLB:Line:42\"";
  private static final String SERVICE_JOURNEY =
    "<ServiceJourney version=\"0\" id=\"FLB:ServiceJourney:1-10-1857-202106151508\"";
  private static final String TIMETABLED_PASSING_TIME =
    "<TimetabledPassingTime version=\"0\" id=\"FLB:TimetabledPassingTime:5\"";
  private static final String DATA_SOURCE_REF = " dataSourceRef=\"GA:R26/-1\"";

  private static String lineFile;

  @BeforeAll
  static void loadLineFile() throws IOException {
    try (
      InputStream inputStream = ValidateDataSourceRefAttributeIntegrationTest.class.getResourceAsStream(
          TEST_DATASET
        );
      ZipInputStream zipInputStream = new ZipInputStream(inputStream)
    ) {
      ZipEntry zipEntry;
      while ((zipEntry = zipInputStream.getNextEntry()) != null) {
        if (LINE_FILE_NAME.equals(zipEntry.getName())) {
          lineFile = new String(zipInputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
      }
    }
    assertNotNull(lineFile);
  }

  @Test
  void unresolvedDataSourceRefAttributesGiveOneWarningPerElement() {
    String lineFileWithDataSourceRefs = addDataSourceRef(
      addDataSourceRef(addDataSourceRef(lineFile, LINE), SERVICE_JOURNEY),
      TIMETABLED_PASSING_TIME
    );

    List<ValidationReportEntry> entries = validate(lineFileWithDataSourceRefs);

    // valid against the 1.13 XSD: no schema error, so the XPath rules ran
    assertTrue(
      entries.stream().noneMatch(entry -> entry.getSeverity().isErrorOrCritical()),
      () -> describe(entries)
    );
    // the TimetabledPassingTime is not checked by NeTEx 2.0
    assertEquals(
      List.of(
        "dataSourceRef GA:R26/-1 on Line does not match any DataSource in the file, which NeTEx 2.0 rejects",
        "dataSourceRef GA:R26/-1 on ServiceJourney does not match any DataSource in the file, which NeTEx 2.0 rejects"
      ),
      netex2CompatibilityWarnings(entries)
        .stream()
        .map(ValidationReportEntry::getMessage)
        .toList(),
      () -> describe(entries)
    );
  }

  @Test
  void fileWithoutDataSourceRefAttributeGivesNoWarning() {
    List<ValidationReportEntry> entries = validate(lineFile);

    assertTrue(netex2CompatibilityWarnings(entries).isEmpty(), () -> describe(entries));
  }

  private static List<ValidationReportEntry> validate(String lineFile) {
    NetexValidatorsRunner runner = NetexValidatorsRunner
      .of()
      .withNetexXMLParser(new NetexXMLParser(Set.of("SiteFrame")))
      .withNetexSchemaValidator(new NetexSchemaValidator(100))
      .withXPathValidators(
        List.of(new XPathRuleValidator(new PublicationDeliveryValidationTreeFactory()))
      )
      .withValidationReportEntryFactory(new SimpleValidationEntryFactory())
      .build();
    return List.copyOf(
      runner
        .validate(
          CODESPACE,
          REPORT_ID,
          LINE_FILE_NAME,
          lineFile.getBytes(StandardCharsets.UTF_8)
        )
        .getValidationReportEntries()
    );
  }

  private static List<ValidationReportEntry> netex2CompatibilityWarnings(
    List<ValidationReportEntry> entries
  ) {
    return entries
      .stream()
      .filter(entry -> ValidateDataSourceRefAttribute.RULE.name().equals(entry.getName()))
      .toList();
  }

  private static String describe(List<ValidationReportEntry> entries) {
    return entries
      .stream()
      .map(entry ->
        entry.getSeverity() + " " + entry.getName() + ": " + entry.getMessage()
      )
      .collect(Collectors.joining("\n"));
  }

  private static String addDataSourceRef(String content, String elementStart) {
    // the element occurs once, so that the attribute is added where expected
    assertEquals(content.indexOf(elementStart), content.lastIndexOf(elementStart));
    assertTrue(content.contains(elementStart));
    return content.replace(elementStart, elementStart + DATA_SOURCE_REF);
  }
}
