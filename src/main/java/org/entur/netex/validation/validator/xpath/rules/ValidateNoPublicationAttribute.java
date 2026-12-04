package org.entur.netex.validation.validator.xpath.rules;

import static org.entur.netex.validation.validator.Severity.WARNING;

import java.util.List;
import net.sf.saxon.s9api.QName;
import net.sf.saxon.s9api.SaxonApiException;
import net.sf.saxon.s9api.XPathSelector;
import net.sf.saxon.s9api.XdmNode;
import net.sf.saxon.s9api.XdmValue;
import org.entur.netex.validation.exception.NetexValidationException;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.ValidationRule;
import org.entur.netex.validation.validator.xpath.AbstractXPathValidationRule;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;

/**
 * Validate that no element carries a publication attribute.
 * <p>
 * The publication attribute on VersionOfObjectStructure is an addition of the Entur NeTEx 1.x
 * schema. It was rejected by CEN (NeTEx-CEN/NeTEx#899) and does not exist in NeTEx 2.0, so any
 * element that carries it is invalid under 2.0, including publication="public", which is the
 * default value and has no effect.
 * <p>
 * publication="restricted" is still needed in NeTEx 1.x to restrict the publication of school bus
 * services (see {@link ValidateRestrictedPublicationOnServiceJourney}). The message therefore only
 * states that NeTEx 2.0 does not define the attribute, and does not ask for its removal.
 * <p>
 * A single file can carry the attribute on thousands of elements. At most one issue is reported
 * per file, with the number of matching elements and the first one in document order. The issue
 * is located at this first element.
 */
public class ValidateNoPublicationAttribute extends AbstractXPathValidationRule {

  public static final String CODE = "NETEX_2_COMPATIBILITY_3";

  static final ValidationRule RULE = new ValidationRule(
    CODE,
    "NeTEx 2 compatibility - publication attribute",
    "%d element(s) have a publication attribute, which NeTEx 2.0 does not define (first: %s)",
    WARNING
  );

  private static final String XPATH = ".//*[@publication]";

  private static final QName ID = new QName("id");

  @Override
  public List<ValidationIssue> validate(XPathRuleValidationContext validationContext) {
    XdmValue nodes = selectElementsWithPublicationAttribute(validationContext);
    if (nodes.isEmpty()) {
      return List.of();
    }
    XdmNode firstNode = (XdmNode) nodes.itemAt(0);
    return List.of(
      new ValidationIssue(
        RULE,
        getXdmNodeLocation(validationContext.getFileName(), firstNode),
        nodes.size(),
        describe(firstNode)
      )
    );
  }

  private static XdmValue selectElementsWithPublicationAttribute(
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
      throw new NetexValidationException("Error while validating rule " + XPATH, e);
    }
  }

  /**
   * The element name followed by its id, or the element name alone if it has no id.
   */
  private static String describe(XdmNode node) {
    String elementName = node.getNodeName().getLocalName();
    String id = node.getAttributeValue(ID);
    return id == null ? elementName : elementName + ' ' + id;
  }

  @Override
  public ValidationRule rule() {
    return RULE;
  }
}
