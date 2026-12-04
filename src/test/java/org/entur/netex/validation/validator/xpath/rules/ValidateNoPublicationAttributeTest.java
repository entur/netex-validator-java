package org.entur.netex.validation.validator.xpath.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.entur.netex.validation.test.xpath.support.TestValidationContextBuilder;
import org.entur.netex.validation.validator.Severity;
import org.entur.netex.validation.validator.ValidationIssue;
import org.junit.jupiter.api.Test;

class ValidateNoPublicationAttributeTest {

  private static final String NETEX_FRAGMENT =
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

  private final ValidateNoPublicationAttribute rule =
    new ValidateNoPublicationAttribute();

  @Test
  void noPublicationAttributeGivesNoWarning() {
    assertTrue(validate(netexFragment("", "", "")).isEmpty());
  }

  @Test
  void publicationAttributeGivesOneWarning() {
    String netexFragment = netexFragment("", PUBLIC, "");
    List<ValidationIssue> validationIssues = validate(netexFragment);

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals("NETEX_2_COMPATIBILITY_3", validationIssue.rule().code());
    assertEquals(Severity.WARNING, validationIssue.rule().severity());
    assertEquals(
      "ServiceJourney ENT:ServiceJourney:1 has a publication attribute, which NeTEx 2.0 does not define",
      validationIssue.message()
    );
    // the issue is located at the element that carries the attribute
    assertEquals("ENT:ServiceJourney:1", validationIssue.dataLocation().getObjectId());
    assertEquals(
      lineOf(netexFragment, "ENT:ServiceJourney:1"),
      validationIssue.dataLocation().getLineNumber()
    );
  }

  @Test
  void eachElementGivesOneWarning() {
    String netexFragment = netexFragment(PUBLIC, PUBLIC, RESTRICTED);
    List<ValidationIssue> validationIssues = validate(netexFragment);

    assertEquals(
      List.of(
        "Line ENT:Line:1",
        "ServiceJourney ENT:ServiceJourney:1",
        "ServiceJourney ENT:ServiceJourney:2"
      ),
      validationIssues.stream().map(issue -> issue.arguments()[0]).toList()
    );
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
  void restrictedPublicationGivesOneWarning() {
    List<ValidationIssue> validationIssues = validate(netexFragment("", "", RESTRICTED));

    assertEquals(1, validationIssues.size());
    assertEquals(
      List.of("ServiceJourney ENT:ServiceJourney:2"),
      Arrays.asList(validationIssues.get(0).arguments())
    );
  }

  @Test
  void elementWithoutIdIsDescribedByItsName() {
    String netexFragment = netexFragment("", "", "")
      .replace("<lines>", "<lines>\n            <Line version=\"1\"" + PUBLIC + "/>");
    List<ValidationIssue> validationIssues = validate(netexFragment);

    assertEquals(1, validationIssues.size());
    ValidationIssue validationIssue = validationIssues.get(0);
    assertEquals(List.of("Line"), Arrays.asList(validationIssue.arguments()));
    assertEquals("(N/A)", validationIssue.dataLocation().getObjectId());
  }

  private List<ValidationIssue> validate(String netexFragment) {
    return rule.validate(
      TestValidationContextBuilder.ofNetexFragment(netexFragment).build()
    );
  }

  private static String netexFragment(
    String linePublication,
    String serviceJourney1Publication,
    String serviceJourney2Publication
  ) {
    return NETEX_FRAGMENT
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
}
