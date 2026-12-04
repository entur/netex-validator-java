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
import org.entur.netex.validation.validator.DataLocation;
import org.entur.netex.validation.validator.ValidationIssue;
import org.entur.netex.validation.validator.ValidationRule;
import org.entur.netex.validation.validator.xpath.AbstractXPathValidationRule;
import org.entur.netex.validation.validator.xpath.XPathRuleValidationContext;
import org.entur.netex.validation.xml.NetexXMLParser;

/**
 * Validate that OperatingDays in ServiceCalendarFrame/operatingDays do not share the same
 * CalendarDate and version within a file.
 * <p>
 * The constraint OperatingDay_UniqueCalendarDateInCalendar exists in NeTEx 1.16, but its field
 * xpath CalendarDate has no namespace prefix, so it never matches and the constraint never fires.
 * NeTEx 2.0 corrects the field to netex:CalendarDate, so two such OperatingDays become a schema
 * validation error.
 * <p>
 * As in the NeTEx 2.0 XSD:
 * <ul>
 *   <li>the scope is a single file: duplicates across files are not reported, duplicates across
 *   ServiceCalendarFrames of the same file are.</li>
 *   <li>only ServiceCalendarFrame/operatingDays is checked: duplicates in
 *   ServiceCalendar/operatingDays are not a NeTEx 2.0 schema error.</li>
 *   <li>an OperatingDay without CalendarDate or without version is ignored (xsd:unique semantics).
 *   This is defensive only: both are mandatory in a file that passed schema validation.</li>
 * </ul>
 * <p>
 * OperatingDays are grouped by (CalendarDate, @version) in a single pass over the document.
 * One issue is reported for each OperatingDay that repeats a (CalendarDate, @version) already seen
 * earlier in the document. The first occurrence is not reported.
 * <p>
 * The CalendarDate is compared as a string, after trimming whitespace. Unlike the xsd:date value
 * space, dates with equivalent timezones (e.g. 2024-01-01Z and 2024-01-01+00:00) are considered
 * distinct. This is acceptable since the Nordic NeTEx Profile does not use timezones on
 * CalendarDate.
 */
public class ValidateDuplicatedOperatingDayCalendarDate
  extends AbstractXPathValidationRule {

  public static final String CODE = "NETEX_2_COMPATIBILITY_9";

  static final ValidationRule RULE = new ValidationRule(
    CODE,
    "NeTEx 2 compatibility - Duplicate OperatingDay date",
    "OperatingDay %s has the same CalendarDate (%s) and version as another OperatingDay in the file, which NeTEx 2.0 rejects",
    WARNING
  );

  private static final String XPATH =
    ".//ServiceCalendarFrame/operatingDays/OperatingDay[@version]";

  private static final QName VERSION = new QName("version");
  private static final QName CALENDAR_DATE = new QName(
    NetexXMLParser.NETEX_NAMESPACE,
    "CalendarDate"
  );

  @Override
  public List<ValidationIssue> validate(XPathRuleValidationContext validationContext) {
    Set<OperatingDayKey> seen = new HashSet<>();
    List<ValidationIssue> validationIssues = new ArrayList<>();
    for (XdmItem item : selectOperatingDays(validationContext)) {
      XdmNode node = (XdmNode) item;
      XdmNode calendarDateNode = getChild(node, CALENDAR_DATE);
      if (calendarDateNode == null) {
        continue;
      }
      String calendarDate = calendarDateNode.getStringValue().trim();
      if (!seen.add(new OperatingDayKey(calendarDate, node.getAttributeValue(VERSION)))) {
        DataLocation dataLocation = getXdmNodeLocation(
          validationContext.getFileName(),
          node
        );
        validationIssues.add(
          new ValidationIssue(
            RULE,
            dataLocation,
            dataLocation.getObjectId(),
            calendarDate
          )
        );
      }
    }
    return validationIssues;
  }

  private static Iterable<XdmItem> selectOperatingDays(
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
   * (CalendarDate, version) of an OperatingDay, the fields of the NeTEx 2.0 uniqueness constraint.
   */
  private record OperatingDayKey(String calendarDate, String version) {}
}
