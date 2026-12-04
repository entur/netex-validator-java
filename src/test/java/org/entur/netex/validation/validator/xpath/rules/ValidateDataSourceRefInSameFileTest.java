package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.entur.netex.validation.test.xpath.support.TestValidationContextBuilder;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.junit.jupiter.api.Test;

class ValidateDataSourceRefInSameFileTest {

  private static final String NETEX_FRAGMENT =
    """
<PublicationDelivery xmlns="http://www.netex.org.uk/netex" version="1.15:NO-NeTEx-networktimetable:1.5">
  <dataObjects>
    <CompositeFrame version="1" id="ENT:CompositeFrame:1">
      <FrameDefaults>
        ${DEFAULT_DATA_SOURCE_REF}
      </FrameDefaults>
      <frames>
        <ResourceFrame id="ENT:ResourceFrame:1" version="1">
          <dataSources>
            ${DATA_SOURCE}
          </dataSources>
        </ResourceFrame>
        <ServiceFrame id="ENT:ServiceFrame:1" version="1">
          <lines>
            <Line id="ENT:Line:1" version="1">
              ${DATA_SOURCE_REF}
            </Line>
          </lines>
        </ServiceFrame>
      </frames>
    </CompositeFrame>
  </dataObjects>
</PublicationDelivery>
""";

  private static final String DATA_SOURCE =
    "<DataSource id=\"ENT:DataSource:1\" version=\"1\"/>";
  private static final String DEFAULT_DATA_SOURCE_REF_1 =
    "<DefaultDataSourceRef ref=\"ENT:DataSource:1\"/>";
  private static final String DEFAULT_DATA_SOURCE_REF_2 =
    "<DefaultDataSourceRef ref=\"ENT:DataSource:2\"/>";
  private static final String DATA_SOURCE_REF_1 =
    "<DataSourceRef ref=\"ENT:DataSource:1\"/>";
  private static final String DATA_SOURCE_REF_3 =
    "<DataSourceRef ref=\"ENT:DataSource:3\"/>";

  private final ValidateDataSourceRefInSameFile rule =
    new ValidateDataSourceRefInSameFile();

  @Test
  void noReferenceGivesNoWarning() {
    assertTrue(validate(netexFragment("", DATA_SOURCE, "")).isEmpty());
  }

  @Test
  void referenceToDataSourceInTheFileGivesNoWarning() {
    assertTrue(
      validate(netexFragment(DEFAULT_DATA_SOURCE_REF_1, DATA_SOURCE, DATA_SOURCE_REF_1))
        .isEmpty()
    );
  }

  /**
   * A versioned reference is checked by the NeTEx 1.x XSD too, it gives no warning if it resolves
   * in the file.
   */
  @Test
  void versionedReferenceToDataSourceInTheFileGivesNoWarning() {
    assertTrue(
      validate(
        netexFragment(
          "<DefaultDataSourceRef ref=\"ENT:DataSource:1\" version=\"1\"/>",
          DATA_SOURCE,
          ""
        )
      )
        .isEmpty()
    );
  }

  /**
   * Typically a line file that refers to a DataSource declared in the common file.
   */
  @Test
  void referenceToDataSourceOutsideTheFileGivesOneWarning() {
    String netexFragment = netexFragment(DEFAULT_DATA_SOURCE_REF_1, "", "");
    List<ValidationIssue> validationIssues = validate(netexFragment);

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals("NETEX_2_COMPATIBILITY_4", validationIssue.rule().code());
    assertEquals(Severity.WARNING, validationIssue.rule().severity());
    assertEquals(
      "DefaultDataSourceRef ENT:DataSource:1 points to a DataSource that is not in the same file, which NeTEx 2.0 rejects",
      validationIssue.message()
    );
    // the issue is located at the reference, which has no id
    assertEquals("(N/A)", validationIssue.dataLocation().getObjectId());
    assertEquals(
      lineOf(netexFragment, DEFAULT_DATA_SOURCE_REF_1),
      validationIssue.dataLocation().getLineNumber()
    );
  }

  @Test
  void twoUnresolvedReferencesGiveTwoWarnings() {
    String netexFragment = netexFragment(
      DEFAULT_DATA_SOURCE_REF_2,
      "",
      DATA_SOURCE_REF_3
    );
    List<ValidationIssue> validationIssues = validate(netexFragment);

    assertEquals(2, validationIssues.size());
    assertEquals(
      List.of("DefaultDataSourceRef", "ENT:DataSource:2"),
      Arrays.asList(validationIssues.get(0).arguments())
    );
    assertEquals(
      lineOf(netexFragment, DEFAULT_DATA_SOURCE_REF_2),
      validationIssues.get(0).dataLocation().getLineNumber()
    );
    assertEquals(
      List.of("DataSourceRef", "ENT:DataSource:3"),
      Arrays.asList(validationIssues.get(1).arguments())
    );
    assertEquals(
      lineOf(netexFragment, DATA_SOURCE_REF_3),
      validationIssues.get(1).dataLocation().getLineNumber()
    );
  }

  @Test
  void onlyUnresolvedReferencesAreReported() {
    String netexFragment = netexFragment(
      DEFAULT_DATA_SOURCE_REF_1,
      DATA_SOURCE,
      DATA_SOURCE_REF_3
    );
    List<ValidationIssue> validationIssues = validate(netexFragment);

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals(
      List.of("DataSourceRef", "ENT:DataSource:3"),
      Arrays.asList(validationIssue.arguments())
    );
    assertEquals(
      lineOf(netexFragment, DATA_SOURCE_REF_3),
      validationIssue.dataLocation().getLineNumber()
    );
  }

  /**
   * NeTEx 2.0 checks the ref attribute only. A version that does not match the DataSource is not
   * reported by this rule (the NeTEx 1.x XSD rejects it already).
   */
  @Test
  void referenceWithAnotherVersionToDataSourceInTheFileGivesNoWarning() {
    assertTrue(
      validate(
        netexFragment(
          "",
          DATA_SOURCE,
          "<DataSourceRef ref=\"ENT:DataSource:1\" version=\"2\"/>"
        )
      )
        .isEmpty()
    );
  }

  /**
   * The XSD does not check a keyref whose field is absent.
   */
  @Test
  void referenceWithoutRefAttributeGivesNoWarning() {
    assertTrue(
      validate(netexFragment("<DefaultDataSourceRef/>", DATA_SOURCE, "")).isEmpty()
    );
  }

  private List<ValidationIssue> validate(String netexFragment) {
    return rule.validate(
      TestValidationContextBuilder.ofNetexFragment(netexFragment).build()
    );
  }

  private static String netexFragment(
    String defaultDataSourceRef,
    String dataSource,
    String dataSourceRef
  ) {
    return NETEX_FRAGMENT
      .replace("${DEFAULT_DATA_SOURCE_REF}", defaultDataSourceRef)
      .replace("${DATA_SOURCE}", dataSource)
      .replace("${DATA_SOURCE_REF}", dataSourceRef);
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
