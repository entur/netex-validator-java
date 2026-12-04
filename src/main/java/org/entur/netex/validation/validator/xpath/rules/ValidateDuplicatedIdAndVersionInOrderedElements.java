package org.entur.netex.validation.validator.xpath.rules;

import static org.entur.netex.validation.validator.Severity.WARNING;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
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
 * At most one issue is reported per element type, with the number of distinct ids used more than
 * once and the first id to be repeated in document order. The issue is located at the first
 * element that repeats an earlier (id, version).
 * <p>
 * As in the NeTEx 2.0 XSD, the scope is a single file: duplicates across files are not reported.
 */
public class ValidateDuplicatedIdAndVersionInOrderedElements
  extends AbstractXPathValidationRule {

  public static final String CODE = "NETEX_2_COMPATIBILITY_2";

  static final ValidationRule RULE = new ValidationRule(
    CODE,
    "NeTEx 2 compatibility - Duplicate id and version in ordered elements",
    "%s: %d id(s) used more than once with the same version, which NeTEx 2.0 rejects even when the order differs (first: %s)",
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
    XdmNode contextNode = validationContext.getXmlNode();
    Map<String, ElementDuplicates> duplicatesByElement = new LinkedHashMap<>();
    for (XdmItem item : selectOrderedElements(validationContext, contextNode)) {
      XdmNode node = (XdmNode) item;
      duplicatesByElement
        .computeIfAbsent(
          node.getNodeName().getLocalName(),
          elementName -> new ElementDuplicates()
        )
        .add(node);
    }

    List<ValidationIssue> validationIssues = new ArrayList<>();
    duplicatesByElement.forEach((elementName, duplicates) -> {
      if (duplicates.firstRepeatedNode != null) {
        validationIssues.add(
          new ValidationIssue(
            RULE,
            getXdmNodeLocation(
              validationContext.getFileName(),
              duplicates.firstRepeatedNode
            ),
            elementName,
            duplicates.duplicatedIds.size(),
            duplicates.duplicatedIds.iterator().next()
          )
        );
      }
    });
    return validationIssues;
  }

  private static Iterable<XdmItem> selectOrderedElements(
    XPathRuleValidationContext validationContext,
    XdmNode contextNode
  ) {
    try {
      XPathSelector selector = validationContext
        .getNetexXMLParser()
        .getXPathCompiler()
        .compile(XPATH)
        .load();
      selector.setContextItem(contextNode);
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
   * (id, version) of an ordered element. A missing version is handled as a distinct value: it is
   * possible on FlexibleStopAssignment, which has no uniqueness constraint in NeTEx 1.16.
   */
  private record IdVersion(String id, String version) {}

  /**
   * Duplicates found so far for one element type.
   */
  private static final class ElementDuplicates {

    private final Set<IdVersion> seen = new HashSet<>();
    private final Set<String> duplicatedIds = new LinkedHashSet<>();
    private XdmNode firstRepeatedNode;

    private void add(XdmNode node) {
      String id = node.getAttributeValue(ID);
      if (!seen.add(new IdVersion(id, node.getAttributeValue(VERSION)))) {
        duplicatedIds.add(id);
        if (firstRepeatedNode == null) {
          firstRepeatedNode = node;
        }
      }
    }
  }
}
