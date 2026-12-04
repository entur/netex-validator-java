package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.SimpleValidationEntryFactory;
import org.entur.netex.validation.validator.ValidationReport;
import org.entur.netex.validation.validator.ValidationReportEntry;
import org.entur.netex.validation.validator.id.DefaultNetexIdRepository;
import org.entur.netex.validation.validator.id.IdVersion;
import org.entur.netex.validation.validator.id.NetexReferenceValidator;
import org.entur.netex.validation.validator.schema.NetexSchemaValidator;
import org.entur.netex.validation.validator.xpath.XPathRuleValidator;
import org.entur.netex.validation.validator.xpath.tree.PublicationDeliveryValidationTreeFactory;
import org.entur.netex.validation.xml.NetexXMLParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Validate a NeTEx 1.13 dataset where the line file refers to a DataSource declared in the common
 * file. The dataset is valid against the 1.13 XSD and NETEX_ID_5 resolves the reference against
 * the common file, but NeTEx 2.0 rejects it.
 */
class ValidateDataSourceRefInSameFileIntegrationTest {

  private static final String TEST_DATASET = "/rb_flb-aggregated-netex.zip";
  private static final String COMMON_FILE_NAME = "_FLB_shared_data.xml";
  private static final String LINE_FILE_NAME = "FLB_FLB-Line-42_42_Flamsbana.xml";
  private static final String CODESPACE = "FLB";
  private static final String REPORT_ID = "report-id-test";

  private static final String RESOURCE_FRAME =
    "<ResourceFrame version=\"1\" id=\"FLB:ResourceFrame:192\">";
  private static final String DATA_SOURCES =
    "<dataSources><DataSource version=\"1\" id=\"FLB:DataSource:1\"/></dataSources>";
  private static final String FRAME_DEFAULTS = "<FrameDefaults>";
  private static final String DEFAULT_DATA_SOURCE_REF =
    "<DefaultDataSourceRef ref=\"FLB:DataSource:1\"/>";

  /**
   * A reference to an element of the same file carries a version, as NETEX_ID_9 requires.
   */
  private static final String VERSIONED_DEFAULT_DATA_SOURCE_REF =
    "<DefaultDataSourceRef ref=\"FLB:DataSource:1\" version=\"1\"/>";

  private String commonFile;
  private String lineFile;

  @BeforeEach
  void loadDataset() throws IOException {
    try (
      InputStream inputStream = getClass().getResourceAsStream(TEST_DATASET);
      ZipInputStream zipInputStream = new ZipInputStream(inputStream)
    ) {
      ZipEntry zipEntry;
      while ((zipEntry = zipInputStream.getNextEntry()) != null) {
        String content = new String(
          zipInputStream.readAllBytes(),
          StandardCharsets.UTF_8
        );
        if (COMMON_FILE_NAME.equals(zipEntry.getName())) {
          commonFile = content;
        } else if (LINE_FILE_NAME.equals(zipEntry.getName())) {
          lineFile = content;
        }
      }
    }
    assertNotNull(commonFile);
    assertNotNull(lineFile);
  }

  @Test
  void lineFileReferringToDataSourceInTheCommonFileGivesOneWarning() {
    String commonFileWithDataSource = insertAfter(
      commonFile,
      RESOURCE_FRAME,
      DATA_SOURCES
    );
    String lineFileWithDataSourceRef = insertAfter(
      lineFile,
      FRAME_DEFAULTS,
      DEFAULT_DATA_SOURCE_REF
    );

    List<ValidationReportEntry> entries = validate(
      commonFileWithDataSource,
      lineFileWithDataSourceRef
    );

    // valid against the 1.13 XSD, and the reference is resolved by NETEX_ID_5
    assertNoErrorAndXPathValidationRan(entries);
    List<ValidationReportEntry> warnings = netex2CompatibilityWarnings(entries);
    assertEquals(1, warnings.size(), () -> describe(entries));
    ValidationReportEntry warning = warnings.get(0);
    assertEquals(LINE_FILE_NAME, warning.getFileName());
    assertEquals(Severity.WARNING, warning.getSeverity());
    assertEquals(
      "DefaultDataSourceRef FLB:DataSource:1 points to a DataSource that is not in the same file, which NeTEx 2.0 rejects",
      warning.getMessage()
    );
  }

  @Test
  void fileDeclaringTheReferencedDataSourceGivesNoWarning() {
    String commonFileWithDataSourceAndRef = insertAfter(
      insertAfter(commonFile, RESOURCE_FRAME, DATA_SOURCES),
      FRAME_DEFAULTS,
      VERSIONED_DEFAULT_DATA_SOURCE_REF
    );

    List<ValidationReportEntry> entries = validate(
      commonFileWithDataSourceAndRef,
      lineFile
    );

    assertNoErrorAndXPathValidationRan(entries);
    assertTrue(netex2CompatibilityWarnings(entries).isEmpty(), () -> describe(entries));
  }

  /**
   * Validate the common file first, then the line file, as Antu does.
   */
  private static List<ValidationReportEntry> validate(
    String commonFile,
    String lineFile
  ) {
    NetexValidatorsRunner runner = NetexValidatorsRunner
      .of()
      .withNetexXMLParser(new NetexXMLParser(Set.of("SiteFrame")))
      .withNetexSchemaValidator(new NetexSchemaValidator(100))
      .withXPathValidators(
        List.of(
          new XPathRuleValidator(new PublicationDeliveryValidationTreeFactory()),
          new NetexReferenceValidator(
            new DefaultNetexIdRepository(),
            List.of(
              ValidateDataSourceRefInSameFileIntegrationTest::acceptStopPlacesAndQuays
            )
          )
        )
      )
      .withValidationReportEntryFactory(new SimpleValidationEntryFactory())
      .build();
    ValidationReport report = new ValidationReport(CODESPACE, REPORT_ID);
    report.addAllValidationReportEntries(
      runner
        .validate(CODESPACE, REPORT_ID, COMMON_FILE_NAME, bytes(commonFile))
        .getValidationReportEntries()
    );
    report.addAllValidationReportEntries(
      runner
        .validate(CODESPACE, REPORT_ID, LINE_FILE_NAME, bytes(lineFile))
        .getValidationReportEntries()
    );
    return List.copyOf(report.getValidationReportEntries());
  }

  /**
   * Stop places and quays are declared in the national stop place register, not in the dataset.
   */
  private static Set<IdVersion> acceptStopPlacesAndQuays(Set<IdVersion> references) {
    return references
      .stream()
      .filter(ref -> ref.getId().contains(":Quay:") || ref.getId().contains(":StopPlace:")
      )
      .collect(Collectors.toSet());
  }

  /**
   * No schema error (CRITICAL) nor NETEX_ID_5 error (ERROR). A schema error would stop the
   * validation of the file before the XPath rules, so check also that the XPath rules ran on the
   * common file: its Operator has no ContactDetails (OPERATOR_4).
   */
  private static void assertNoErrorAndXPathValidationRan(
    List<ValidationReportEntry> entries
  ) {
    assertTrue(
      entries.stream().noneMatch(entry -> entry.getSeverity().isErrorOrCritical()),
      () -> describe(entries)
    );
    assertTrue(
      entries
        .stream()
        .anyMatch(entry ->
          COMMON_FILE_NAME.equals(entry.getFileName()) &&
          "Operator missing ContactDetails".equals(entry.getName())
        ),
      () -> describe(entries)
    );
  }

  private static List<ValidationReportEntry> netex2CompatibilityWarnings(
    List<ValidationReportEntry> entries
  ) {
    return entries
      .stream()
      .filter(entry -> ValidateDataSourceRefInSameFile.RULE.name().equals(entry.getName())
      )
      .toList();
  }

  private static String describe(List<ValidationReportEntry> entries) {
    return entries
      .stream()
      .map(entry ->
        entry.getSeverity() +
        " " +
        entry.getFileName() +
        " " +
        entry.getName() +
        ": " +
        entry.getMessage()
      )
      .collect(Collectors.joining("\n"));
  }

  private static String insertAfter(String content, String anchor, String insertion) {
    assertFalse(content.contains(insertion));
    // the anchor occurs once, so that the insertion applies where expected
    assertEquals(content.indexOf(anchor), content.lastIndexOf(anchor), anchor);
    String result = content.replace(anchor, anchor + insertion);
    assertTrue(result.contains(anchor + insertion));
    return result;
  }

  private static byte[] bytes(String content) {
    return content.getBytes(StandardCharsets.UTF_8);
  }
}
