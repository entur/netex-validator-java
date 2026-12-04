package org.entur.netex.validation.validator.xpath.rules;

import static org.entur.netex.validation.validator.Severity.WARNING;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.sf.saxon.om.NamespaceUri;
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
import org.entur.netex.validation.xml.NetexXMLParser;

/**
 * Validate that the dataSourceRef attribute of an element refers to a DataSource declared in the
 * same file.
 * <p>
 * NeTEx 1.x does not check the dataSourceRef attribute. NeTEx 2.0 adds the keyref
 * DataSourceRef_AnyKeyRef, which checks the dataSourceRef attribute of a fixed list of element
 * types against DataSource/@id in the same PublicationDelivery. A free-text value, or the id of a
 * DataSource declared in another file of the dataset, is therefore valid in NeTEx 1.x but rejected
 * by NeTEx 2.0. NETEX_ID_5 does not report it, since it checks only ref attributes.
 * <p>
 * Only the element types checked by NeTEx 2.0 are reported:
 * <ul>
 *   <li>the element types selected by the keyref DataSourceRef_AnyKeyRef. Their names are listed in
 *   the resource {@value #KEYREF_SELECTOR_RESOURCE}, extracted from the NeTEx 2.0 XSD. For example
 *   the dataSourceRef attribute of a TimetabledPassingTime is not checked by NeTEx 2.0 and is not
 *   reported.</li>
 *   <li>DataSource, through the keyref DataSourceRef_AnyVersionedKeyRef, with the fields
 *   (@dataSourceRef, @version): the attribute must match the id of a DataSource of the same
 *   version. The message then gives the version too. A DataSource without a version is not checked
 *   by this keyref and is not reported.</li>
 * </ul>
 * The values are compared as strings, as the XSD does: the attribute type is a normalizedString,
 * whose surrounding whitespace is significant. Elements skipped by the XML parser are not seen.
 * DataSources are declared in ResourceFrame, outside the elements that are typically skipped
 * (SiteFrame); a DataSource declared in a skipped element would not be found, and the references
 * to it would be reported.
 * <p>
 * One issue is reported per unresolved attribute, located at the element that carries it.
 */
public class ValidateDataSourceRefAttribute extends AbstractXPathValidationRule {

  public static final String CODE = "NETEX_2_COMPATIBILITY_5";

  static final ValidationRule RULE = new ValidationRule(
    CODE,
    "NeTEx 2 compatibility - Unresolvable dataSourceRef attribute",
    "dataSourceRef %s on %s does not match any DataSource in the file, which NeTEx 2.0 rejects",
    WARNING
  );

  static final String KEYREF_SELECTOR_RESOURCE = "DataSourceRef_AnyKeyRef-selector.txt";

  /**
   * Local names of the NeTEx elements selected by the keyref DataSourceRef_AnyKeyRef.
   */
  static final Set<String> KEYREF_SELECTOR = loadKeyrefSelector();

  private static final String DATA_SOURCE = "DataSource";

  private static final NamespaceUri NETEX_NAMESPACE = NamespaceUri.of(
    NetexXMLParser.NETEX_NAMESPACE
  );

  private static final String DATA_SOURCES_XPATH = ".//DataSource";

  private static final String DATA_SOURCE_REFS_XPATH = ".//*[@dataSourceRef]";

  private static final QName ID = new QName("id");
  private static final QName VERSION = new QName("version");
  private static final QName DATA_SOURCE_REF = new QName("dataSourceRef");

  /**
   * The DataSources are collected into sets, then a single scan of the document selects every
   * element with a dataSourceRef attribute. The lookups are done in Java, so that the cost does not
   * grow with the number of DataSources.
   */
  @Override
  public List<ValidationIssue> validate(XPathRuleValidationContext validationContext) {
    Set<String> dataSourceIds = new HashSet<>();
    Set<IdVersion> dataSourceIdVersions = new HashSet<>();
    for (XdmItem item : select(validationContext, DATA_SOURCES_XPATH)) {
      XdmNode dataSource = (XdmNode) item;
      String id = dataSource.getAttributeValue(ID);
      if (id != null) {
        dataSourceIds.add(id);
        dataSourceIdVersions.add(
          new IdVersion(id, dataSource.getAttributeValue(VERSION))
        );
      }
    }

    List<ValidationIssue> validationIssues = new ArrayList<>();
    for (XdmItem item : select(validationContext, DATA_SOURCE_REFS_XPATH)) {
      XdmNode node = (XdmNode) item;
      QName nodeName = node.getNodeName();
      if (!NETEX_NAMESPACE.equals(nodeName.getNamespaceUri())) {
        continue;
      }
      String localName = nodeName.getLocalName();
      String dataSourceRef = node.getAttributeValue(DATA_SOURCE_REF);
      if (DATA_SOURCE.equals(localName)) {
        String version = node.getAttributeValue(VERSION);
        if (
          version != null &&
          !dataSourceIdVersions.contains(new IdVersion(dataSourceRef, version))
        ) {
          validationIssues.add(
            issue(
              validationContext,
              node,
              dataSourceRef + " version " + version,
              localName
            )
          );
        }
      } else if (
        KEYREF_SELECTOR.contains(localName) && !dataSourceIds.contains(dataSourceRef)
      ) {
        validationIssues.add(issue(validationContext, node, dataSourceRef, localName));
      }
    }
    return validationIssues;
  }

  private ValidationIssue issue(
    XPathRuleValidationContext validationContext,
    XdmNode node,
    String dataSourceRef,
    String elementName
  ) {
    return new ValidationIssue(
      RULE,
      getXdmNodeLocation(validationContext.getFileName(), node),
      dataSourceRef,
      elementName
    );
  }

  private static XdmValue select(
    XPathRuleValidationContext validationContext,
    String xpath
  ) {
    try {
      XPathSelector selector = validationContext
        .getNetexXMLParser()
        .getXPathCompiler()
        .compile(xpath)
        .load();
      selector.setContextItem(validationContext.getXmlNode());
      return selector.evaluate();
    } catch (SaxonApiException e) {
      throw new NetexValidationException("Error while validating rule " + xpath, e);
    }
  }

  private record IdVersion(String id, String version) {}

  private static Set<String> loadKeyrefSelector() {
    try (
      InputStream inputStream = ValidateDataSourceRefAttribute.class.getResourceAsStream(
          KEYREF_SELECTOR_RESOURCE
        )
    ) {
      if (inputStream == null) {
        throw new IllegalStateException(
          "Resource not found: " + KEYREF_SELECTOR_RESOURCE
        );
      }
      BufferedReader reader = new BufferedReader(
        new InputStreamReader(inputStream, StandardCharsets.UTF_8)
      );
      return reader
        .lines()
        .map(String::strip)
        .filter(line -> !line.isEmpty() && !line.startsWith("#"))
        .collect(Collectors.toUnmodifiableSet());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Override
  public ValidationRule rule() {
    return RULE;
  }
}
