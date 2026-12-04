package org.entur.netex.validation.validator.xpath.rules;

import static org.entur.netex.validation.validator.Severity.WARNING;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.sf.saxon.s9api.QName;
import net.sf.saxon.s9api.SaxonApiException;
import net.sf.saxon.s9api.XPathSelector;
import net.sf.saxon.s9api.XdmItem;
import net.sf.saxon.s9api.XdmNode;
import org.entur.netex.validation.exception.NetexValidationException;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.ValidationRule;
import org.entur.netex.validation.validator.xpath.AbstractXPathValidationRule;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;

/**
 * Validate that ordered elements do not reuse the same id and version within a file.
 * <p>
 * In NeTEx 1.x, the uniqueness constraints on these elements are keyed on
 * (@id, @version, @order): two elements can share an id and a version as long as their order
 * differs. NeTEx 2.0 drops @order from these constraints, so any such reuse becomes a schema
 * validation error.
 * <p>
 * Elements are grouped by (element name, @id, @version) in a single pass over the document.
 * One issue is reported for each element that repeats an (element name, @id, @version) already
 * seen earlier in the document. The first occurrence is not reported.
 * <p>
 * As in the NeTEx 2.0 XSD, the scope is a single file: duplicates across files are not reported.
 */
public class ValidateDuplicatedIdAndVersionInOrderedElements
  extends AbstractXPathValidationRule {

  public static final String CODE = "NETEX_2_COMPATIBILITY_2";

  static final ValidationRule RULE = new ValidationRule(
    CODE,
    "NeTEx 2 compatibility - Duplicate id and version in ordered elements",
    "%s %s reuses an id and version already used in the file, which NeTEx 2.0 rejects even when the order differs",
    WARNING
  );

  /**
   * Ordered elements whose uniqueness constraint is keyed on (@id, @version) in NeTEx 2.0.
   */
  private static final List<String> ORDERED_ELEMENTS = List.of(
    "DayTypeAssignment",
    "NoticeAssignment",
    "PassengerStopAssignment",
    "FlexibleStopAssignment",
    "ServiceLinkInJourneyPattern",
    "TimingLinkInJourneyPattern",
    "StopPointInJourneyPattern",
    "TimingPointInJourneyPattern",
    "PointOnRoute"
  );

  private static final String XPATH =
    ".//(" + String.join("|", ORDERED_ELEMENTS) + ")[@id]";

  private static final QName ID = new QName("id");
  private static final QName VERSION = new QName("version");

  @Override
  public List<ValidationIssue> validate(XPathRuleValidationContext validationContext) {
    Set<ElementKey> seen = new HashSet<>();
    List<ValidationIssue> validationIssues = new ArrayList<>();
    for (XdmItem item : selectOrderedElements(validationContext)) {
      XdmNode node = (XdmNode) item;
      String elementName = node.getNodeName().getLocalName();
      String id = node.getAttributeValue(ID);
      if (!seen.add(new ElementKey(elementName, id, node.getAttributeValue(VERSION)))) {
        validationIssues.add(
          new ValidationIssue(
            RULE,
            getXdmNodeLocation(validationContext.getFileName(), node),
            elementName,
            id
          )
        );
      }
    }
    return validationIssues;
  }

  private static Iterable<XdmItem> selectOrderedElements(
    XPathRuleValidationContext validationContext
  ) {
    try {
      XPathSelector selector = validationContext
        .getNetexXMLParser()
        .getXPathCompiler()
        .compile(XPATH)
        .load();
      selector.setContextItem(validationContext.getXmlNode());
      return selector.evaluate();
    } catch (SaxonApiException e) {
      throw new NetexValidationException("Error while validating rule", e);
    }
  }

  @Override
  public ValidationRule rule() {
    return RULE;
  }

  /**
   * (element name, id, version) of an ordered element. A missing version is handled as a distinct
   * value: it is possible on FlexibleStopAssignment, which has no uniqueness constraint in NeTEx
   * 1.16.
   */
  private record ElementKey(String elementName, String id, String version) {}
}
