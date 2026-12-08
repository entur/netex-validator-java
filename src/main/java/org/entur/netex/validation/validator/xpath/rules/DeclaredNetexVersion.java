package org.entur.netex.validation.validator.xpath.rules;

import java.util.Arrays;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.stream.Collectors;
import net.sf.saxon.s9api.QName;
import net.sf.saxon.s9api.XdmNode;
import org.rutebanken.netex.validation.NeTExValidator;

/**
 * The NeTEx schema version a PublicationDelivery declares: {@code "1.15"} in
 * {@code "1.15:NO-NeTEx-networktimetable:1.5"}.
 *
 * <p>Shared by the rules that check the declared version. Each of them asks a question here rather
 * than taking the version apart itself.
 */
record DeclaredNetexVersion(String version) {
  private static final QName VERSION_ATTRIBUTE = new QName("version");

  /**
   * The version a PublicationDelivery declares, or empty when there is none to read: no version
   * attribute, or an attribute that is not three colon-separated segments. That is the same split
   * as {@code NetexSchemaRepository.getSchemaVersion}, so a version this cannot read is one the
   * schema validation cannot select a schema for either.
   */
  static Optional<DeclaredNetexVersion> of(XdmNode publicationDelivery) {
    String versionAttribute = publicationDelivery.getAttributeValue(VERSION_ATTRIBUTE);
    if (versionAttribute == null) {
      return Optional.empty();
    }
    String[] segments = versionAttribute.split(":");
    return segments.length == 3
      ? Optional.of(new DeclaredNetexVersion(segments[0]))
      : Optional.empty();
  }

  /**
   * The version a file declares for one of the schemas netex-java-model ships. {@code toString()}
   * returns the version the enum carries, and for the oldest schema that is {@code 1.04beta},
   * which is not a version any file declares - a file declares {@code 1.04}. Only the numeric part
   * is therefore kept.
   */
  static DeclaredNetexVersion of(NeTExValidator.NetexVersion schemaVersion) {
    String numericPart = schemaVersion.toString().replaceAll("[^0-9.]", "");
    return new DeclaredNetexVersion(numericPart);
  }

  /**
   * Every version a file may declare and find a schema for. Fixed for the life of the JVM: it is
   * the schemas netex-java-model ships.
   */
  static final Set<String> AVAILABLE_SCHEMA_VERSIONS = Arrays
    .stream(NeTExValidator.NetexVersion.values())
    .map(schemaVersion -> of(schemaVersion).version())
    .collect(Collectors.toUnmodifiableSet());

  /**
   * Whether the major version is above the given one: {@code 1.16.1} has major version 1,
   * {@code 2.0} and {@code 2.x} have 2. False when there is no major version to read, which leaves
   * such a version to the check for a version there is a schema for.
   */
  boolean isMajorVersionAbove(int latestSupportedMajorVersion) {
    OptionalInt majorVersion = NetexVersionNumber.parseMajor(version);
    return (
      majorVersion.isPresent() && majorVersion.getAsInt() > latestSupportedMajorVersion
    );
  }

  /**
   * Whether this version comes before the given one: {@code 1.5} is below {@code 1.16},
   * {@code 1.04} is below both, and {@code 1.16.1} is below neither. A version that cannot be read
   * as numbers is below nothing, since there is no way to order it.
   */
  boolean isBelow(DeclaredNetexVersion other) {
    Optional<NetexVersionNumber> thisVersion = NetexVersionNumber.parse(version);
    Optional<NetexVersionNumber> otherVersion = NetexVersionNumber.parse(other.version());
    return (
      thisVersion.isPresent() &&
      otherVersion.isPresent() &&
      thisVersion.get().compareTo(otherVersion.get()) < 0
    );
  }
}
