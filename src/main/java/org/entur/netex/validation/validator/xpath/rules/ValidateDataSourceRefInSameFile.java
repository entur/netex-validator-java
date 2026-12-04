package org.entur.netex.validation.validator.xpath.rules;

import static org.entur.netex.validation.validator.Severity.WARNING;

import java.util.ArrayList;
import java.util.List;
import net.sf.saxon.s9api.QName;
import net.sf.saxon.s9api.SaxonApiException;
import net.sf.saxon.s9api.XPathSelector;
import net.sf.saxon.s9api.XdmItem;
import net.sf.saxon.s9api.XdmNode;
import net.sf.saxon.s9api.XdmValue;
import org.entur.netex.validation.exception.NetexValidationException;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.ValidationRule;
import org.entur.netex.validation.validator.xpath.AbstractXPathValidationRule;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;

/**
 * Validate that DataSourceRef and DefaultDataSourceRef refer to a DataSource declared in the same
 * file.
 * <p>
 * The keyref DataSource_AnyKeyRef checks these references against the DataSources of the
 * PublicationDelivery:
 * <ul>
 *   <li>In NeTEx 1.x it refers to DataSource_AnyVersionedKey, with the fields (@ref, @version).
 *   A reference without a version has an empty field and is not checked by the XSD.</li>
 *   <li>In NeTEx 2.0 it refers to DataSource_AnyKey, with the single field @ref, so every
 *   reference is checked.</li>
 * </ul>
 * XSD key references resolve within one document. A reference to a DataSource declared in another
 * file of the dataset, typically the common file, is therefore valid in NeTEx 1.x but rejected by
 * NeTEx 2.0. NETEX_ID_5 does not report this case, since it resolves references against the
 * common files.
 * <p>
 * A reference without a ref attribute is not reported: the XSD does not check a keyref whose
 * field is absent. References located in elements skipped by the XML parser are not seen.
 * <p>
 * One issue is reported per unresolved reference, located at the reference. In practice a file
 * has at most a few of them, typically one FrameDefaults/DefaultDataSourceRef.
 */
public class ValidateDataSourceRefInSameFile extends AbstractXPathValidationRule {

  public static final String CODE = "NETEX_2_COMPATIBILITY_4";

  static final ValidationRule RULE = new ValidationRule(
    CODE,
    "NeTEx 2 compatibility - DataSource reference outside the file",
    "%s %s points to a DataSource that is not in the same file, which NeTEx 2.0 rejects",
    WARNING
  );

  /**
   * The references are selected as in the XSD keyref selector. The DataSource ids are bound with
   * "let": they must not be inlined as a relative path (.//DataSource/@id) in the predicate, where
   * the context item is the reference element.
   */
  private static final String XPATH =
    "let $dataSourceIds := .//DataSource/@id " +
    "return (.//DataSourceRef | .//DefaultDataSourceRef)[@ref][not(@ref = $dataSourceIds)]";

  private static final QName REF = new QName("ref");

  @Override
  public List<ValidationIssue> validate(XPathRuleValidationContext validationContext) {
    List<ValidationIssue> validationIssues = new ArrayList<>();
    for (XdmItem item : selectUnresolvedReferences(validationContext)) {
      XdmNode node = (XdmNode) item;
      validationIssues.add(
        new ValidationIssue(
          RULE,
          getXdmNodeLocation(validationContext.getFileName(), node),
          node.getNodeName().getLocalName(),
          node.getAttributeValue(REF)
        )
      );
    }
    return validationIssues;
  }

  private static XdmValue selectUnresolvedReferences(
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

  @Override
  public ValidationRule rule() {
    return RULE;
  }
}
