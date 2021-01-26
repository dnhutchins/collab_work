package org.sakaiproject.sitemanage.api.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.Comparator;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@ToString
@JsonPropertyOrder({"id", "term", "term-abbreviation"})
public class Roster {

  // Boolean natural ordering is false before true which is the order we want to ensure.
  private static final Comparator<Roster> WAITLIST_LAST = Comparator.comparing(Roster::isWaitlist);

  public static final Comparator<Roster> BY_MNEMONIC =
      Comparator.comparing(Roster::getMnemonic).thenComparing(WAITLIST_LAST);
  public static final Comparator<Roster> BY_COURSE =
      Comparator.comparing(Roster::getCourse).thenComparing(WAITLIST_LAST);
  public static final Comparator<Roster> BY_SECTION =
      Comparator.comparing(Roster::getSection).thenComparing(WAITLIST_LAST);
  public static final Comparator<Roster> BY_MNEMONIC_THEN_COURSE_THEN_SECTION =
      Comparator.comparing(Roster::getMnemonic)
          .thenComparing(Roster::getCourse)
          .thenComparing(Roster::getSection)
          .thenComparing(WAITLIST_LAST);
  public static final Comparator<Roster> BY_MNEMONIC_THEN_SECTION_THEN_COURSE =
      Comparator.comparing(Roster::getMnemonic)
          .thenComparing(Roster::getSection)
          .thenComparing(Roster::getCourse)
          .thenComparing(WAITLIST_LAST);
  public static final Comparator<Roster> BY_COURSE_THEN_MNEMONIC_THEN_SECTION =
      Comparator.comparing(Roster::getCourse)
          .thenComparing(Roster::getMnemonic)
          .thenComparing(Roster::getSection)
          .thenComparing(WAITLIST_LAST);
  public static final Comparator<Roster> BY_COURSE_THEN_SECTION_THEN_MNEMONIC =
      Comparator.comparing(Roster::getCourse)
          .thenComparing(Roster::getSection)
          .thenComparing(Roster::getMnemonic)
          .thenComparing(WAITLIST_LAST);
  public static final Comparator<Roster> BY_SECTION_THEN_MNEMONIC_THEN_COURSE =
      Comparator.comparing(Roster::getSection)
          .thenComparing(Roster::getMnemonic)
          .thenComparing(Roster::getCourse)
          .thenComparing(WAITLIST_LAST);
  public static final Comparator<Roster> BY_SECTION_THEN_COURSE_THEN_MNEMONIC =
      Comparator.comparing(Roster::getSection)
          .thenComparing(Roster::getCourse)
          .thenComparing(Roster::getMnemonic)
          .thenComparing(WAITLIST_LAST);

  @Getter @Setter private String id;
  @Getter @Setter private String term;

  @Getter
  @Setter
  @JsonProperty("term-abbreviation")
  private String termAbbreviation;

  @Getter @Setter private String mnemonic;
  @Getter @Setter private String course;
  @Getter @Setter private String section;
  @Getter @Setter private String name;
  @Getter @Setter private String topic;
  @Getter @Setter private String category;
  @Getter @Setter private Set<String> instructors;
  @Getter @Setter private int enrollment;
  @Getter @Setter private String schedule;
  @Getter @Setter private boolean dependent;
  @Getter @Setter private boolean waitlist;
}
