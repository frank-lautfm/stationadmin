package de.stationadmin.base.playlist.validation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;

import de.stationadmin.base.playlist.Playlist;
import de.stationadmin.base.playlist.Playlist.Entry;
import de.stationadmin.base.track.BasicTrack;
import de.stationadmin.base.track.TrackRegistry;

/**
 * Unit tests for {@link GVLValidator}.
 */
public class GVLValidatorTest {

  private static final int SONG_LENGTH = 240;

  private GVLValidator validator;
  private Playlist playlist;
  private int nextId;
  private int fillerCnt;

  @Before
  public void setUp() {
    this.validator = new GVLValidator();
    this.playlist = new Playlist(new TrackRegistry());
    this.nextId = 100;
    this.fillerCnt = 0;
  }

  // ---------------------------------------------------------------- helpers

  private void add(int type, String artist, int length) {
    BasicTrack track = new BasicTrack();
    track.setId(this.nextId++);
    track.setArtist(artist);
    track.setTitle("Title " + track.getId());
    track.setLength(length);
    track.setType(type);
    this.playlist.addTrack(track);
    this.playlist.setLength(this.playlist.getLength() == 0 ? length : this.playlist.getLength() + length);
  }

  private void song(String... artists) {
    for (String artist : artists) {
      this.add(BasicTrack.TYPE_MUSIC, artist, SONG_LENGTH);
    }
  }

  private void filler(int count) {
    for (int i = 0; i < count; i++) {
      this.song("Filler " + (this.fillerCnt++));
    }
  }

  private void word(int length) {
    this.add(BasicTrack.TYPE_WORD, "Moderator", length);
  }

  private void news(int length) {
    this.add(BasicTrack.TYPE_NEWS, "News", length);
  }

  private void jingle(int length) {
    this.add(BasicTrack.TYPE_JINGLE, "Jingle", length);
  }

  private List<Entry> violations(boolean rollover) {
    List<Entry> violations = new ArrayList<Entry>();
    boolean ok = this.validator.validate(this.playlist, violations, rollover);
    assertEquals(violations.isEmpty(), ok);
    return violations;
  }

  private boolean valid() {
    return this.violations(false).isEmpty();
  }

  private static Set<String> set(String... values) {
    return new LinkedHashSet<String>(Arrays.asList(values));
  }

  // ---------------------------------------------------------- artist parsing

  @Test
  public void normalizeIgnoresCaseAndNonAlphanumerics() {
    assertEquals("acdc", GVLValidator.normalize("AC/DC"));
    assertEquals("acdc", GVLValidator.normalize("a.c. d-c"));
    assertEquals("beyonce1", GVLValidator.normalize("  Beyonce 1 "));
  }

  @Test
  public void normalizeKeepsNamesWithoutAlphanumerics() {
    assertEquals("!!!", GVLValidator.normalize("!!!"));
    assertEquals("???", GVLValidator.normalize(" ? ? ? "));
    assertFalse(GVLValidator.normalize("!!!").equals(GVLValidator.normalize("???")));
  }

  @Test
  public void splitArtistsHandlesAllSeparators() {
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A feat. B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A feat B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A ft. B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A ft B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A featuring B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A vs. B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A vs B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A x B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A, B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A & B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A&B"));
  }

  @Test
  public void splitArtistsIsCaseInsensitiveAndHandlesBrackets() {
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A FEAT. B"));
    assertEquals(set("a", "b"), GVLValidator.splitArtists("A (feat. B)"));
    assertEquals(set("a", "b", "c"), GVLValidator.splitArtists("A [ft. B] & C"));
  }

  @Test
  public void splitArtistsMultipleSeparators() {
    assertEquals(set("earth", "wind", "fire"), GVLValidator.splitArtists("Earth, Wind & Fire"));
  }

  @Test
  public void splitArtistsDoesNotSplitInsideWords() {
    assertEquals(set("axel"), GVLValidator.splitArtists("Axel"));
    assertEquals(set("softrock"), GVLValidator.splitArtists("SoftRock"));
    assertEquals(set("xavier"), GVLValidator.splitArtists("Xavier"));
    assertEquals(set("ftisland"), GVLValidator.splitArtists("FTisland"));
    assertEquals(set("vsop"), GVLValidator.splitArtists("VSOP"));
  }

  @Test
  public void splitArtistsSymbolOnlyName() {
    assertEquals(set("!!!"), GVLValidator.splitArtists("!!!"));
  }

  // ------------------------------------------------------------ simple cases

  @Test
  public void emptyPlaylistIsValid() {
    assertTrue(this.violations(true).isEmpty());
  }

  @Test
  public void shuffleIsNotChecked() {
    this.song("A", "A", "A", "A", "A");
    this.playlist.setShuffle(true);
    assertTrue(this.violations(true).isEmpty());
  }

  @Test
  public void differentArtistsAreValid() {
    this.filler(30);
    assertTrue(this.violations(true).isEmpty());
  }

  // -------------------------------------------------------------- in a row

  @Test
  public void threeInARowAreOk() {
    this.song("A", "A", "A");
    this.filler(5);
    assertTrue(this.valid());
  }

  @Test
  public void fourInARowAreViolation() {
    this.filler(2);
    this.song("A", "A", "A", "A");
    this.filler(2);
    List<Entry> violations = this.violations(false);
    assertEquals(4, violations.size());
    for (Entry e : violations) {
      assertEquals("A", e.getTrack().getArtist());
    }
  }

  @Test
  public void artistMatchingIsCaseInsensitive() {
    this.song("Artist", "ARTIST", "artist", "aRtIsT");
    assertFalse(this.valid());
  }

  @Test
  public void punctuationIsIgnoredForMatching() {
    this.song("AC/DC", "ACDC", "A.C.D.C.", "ac-dc");
    assertFalse(this.valid());
  }

  @Test
  public void symbolOnlyNamesAreNotMerged() {
    this.song("!!!", "???", "!!!", "???", "!!!", "???");
    assertTrue(this.valid());
  }

  @Test
  public void identicalSymbolOnlyNamesAreMatched() {
    this.song("!!!", "!!!", "!!!", "!!!");
    assertFalse(this.valid());
  }

  @Test
  public void featuredArtistCounts() {
    this.song("A", "A feat. B", "C", "B", "A ft. B", "A & B");
    // A: 4 of 6, not in a row, within limits. B: 4 within limits -> ok
    assertTrue(this.valid());
    this.song("A feat. B");
    // A: 5 within 10 tracks
    assertFalse(this.valid());
  }

  @Test
  public void differentSeparatorsContributeToSameArtist() {
    this.song("A", "A feat. B", "B & A", "A x C");
    List<Entry> violations = this.violations(false);
    assertEquals(4, violations.size());
  }

  @Test
  public void collaborationIsNotTheSameAsSoloArtist() {
    // "A & B" counts for A and B individually, so B is not affected by A-only tracks
    this.song("A", "A", "A", "A & B");
    assertFalse(this.valid());
    List<Entry> violations = this.violations(false);
    assertEquals(4, violations.size());
  }

  // ----------------------------------------------------- 4 within 10 tracks

  @Test
  public void fourWithinTenTracksAreOk() {
    this.song("A");
    this.filler(1);
    this.song("A");
    this.filler(1);
    this.song("A");
    this.filler(1);
    this.song("A");
    this.filler(10);
    assertTrue(this.valid());
  }

  @Test
  public void fiveWithinTenTracksAreViolation() {
    for (int i = 0; i < 5; i++) {
      this.song("A");
      if (i < 4) {
        this.filler(1);
      }
    }
    this.filler(10);
    List<Entry> violations = this.violations(false);
    assertEquals(5, violations.size());
  }

  @Test
  public void fiveWithinElevenTracksAreOk() {
    // positions 0, 2, 4, 6, 10 -> 5th is the 11th track
    this.song("A");
    this.filler(1);
    this.song("A");
    this.filler(1);
    this.song("A");
    this.filler(1);
    this.song("A");
    this.filler(3);
    this.song("A");
    this.filler(10);
    assertTrue(this.valid());
  }

  // ------------------------------------------------------ 6 within 3 hours

  @Test
  public void sixWithinThreeHoursAreOk() {
    for (int i = 0; i < 6; i++) {
      this.song("A");
      this.filler(3);
    }
    assertTrue(this.valid());
  }

  @Test
  public void sevenWithinThreeHoursAreViolation() {
    // 7 titles, one every 4 tracks = 16 min, whole span 96 min
    for (int i = 0; i < 7; i++) {
      this.song("A");
      this.filler(3);
    }
    List<Entry> violations = this.violations(false);
    assertEquals(7, violations.size());
  }

  @Test
  public void sevenTitlesSpreadOverMoreThanThreeHoursAreOk() {
    // 7th title starts 6 * 31 tracks * 4 min = 12.4h after first
    for (int i = 0; i < 7; i++) {
      this.song("A");
      this.filler(10);
    }
    assertTrue(this.valid());
  }

  @Test
  public void sevenTitlesJustInsideThreeHoursAreViolation() {
    // distance between 1st and 7th start: 6 * 7 tracks * 240s = 10080s < 10800 -> violation
    for (int i = 0; i < 7; i++) {
      this.song("A");
      this.filler(6);
    }
    assertFalse(this.valid());
  }

  @Test
  public void sevenTitlesExactlyThreeHoursApartAreOk() {
    // 6 * 8 tracks * 240s = 11520s >= 10800 -> ok
    for (int i = 0; i < 7; i++) {
      this.song("A");
      this.filler(7);
    }
    assertTrue(this.valid());
  }

  // ------------------------------------------------------------- moderation

  @Test
  public void longModerationInterruptsRow() {
    this.song("A", "A", "A");
    this.word(61);
    this.song("A");
    this.filler(10);
    assertTrue(this.valid());
  }

  @Test
  public void moderationOfExactlyOneMinuteDoesNotInterruptRow() {
    this.song("A", "A", "A");
    this.word(60);
    this.song("A");
    this.filler(10);
    assertFalse(this.valid());
  }

  @Test
  public void shortModerationDoesNotInterruptRow() {
    this.song("A", "A", "A");
    this.word(20);
    this.song("A");
    this.filler(10);
    assertFalse(this.valid());
  }

  @Test
  public void longNewsInterruptsRow() {
    this.song("A", "A", "A");
    this.news(61);
    this.song("A");
    this.filler(10);
    assertTrue(this.valid());
  }

  @Test
  public void shortNewsDoesNotInterruptRow() {
    this.song("A", "A", "A");
    this.news(60);
    this.song("A");
    this.filler(10);
    assertFalse(this.valid());
  }

  @Test
  public void jingleDoesNotInterruptRow() {
    this.song("A", "A", "A");
    this.jingle(120);
    this.song("A");
    this.filler(10);
    assertFalse(this.valid());
  }

  @Test
  public void moderationDoesNotInterruptTenTrackRule() {
    // 3 + moderation + 3 = 6 titles within 10 tracks
    this.song("A", "A", "A");
    this.word(120);
    this.song("A", "A", "A");
    this.filler(10);
    assertFalse(this.valid());
  }

  @Test
  public void moderationDoesNotInterruptThreeHourRule() {
    for (int i = 0; i < 7; i++) {
      this.song("A");
      this.word(120);
      this.filler(3);
    }
    assertFalse(this.valid());
  }

  // --------------------------------------------------------------- rollover

  @Test
  public void rowAcrossPlaylistWrapIsOnlyFoundWithRollover() {
    this.song("A");
    this.filler(50); // playlist longer than 3 hours
    this.song("A", "A", "A");
    assertTrue(this.violations(false).isEmpty());
    assertFalse(this.violations(true).isEmpty());
  }

  @Test
  public void longModerationAtEndPreventsRolloverRow() {
    this.song("A");
    this.filler(50); // playlist longer than 3 hours
    this.song("A", "A", "A");
    this.word(90);
    assertTrue(this.violations(true).isEmpty());
  }

  @Test
  public void validateWithoutFlagChecksRollover() {
    this.song("A");
    this.filler(50); // playlist longer than 3 hours
    this.song("A", "A", "A");
    List<Entry> violations = new ArrayList<Entry>();
    assertFalse(this.validator.validate(this.playlist, violations));
    assertFalse(violations.isEmpty());
  }

  @Test
  public void violationsContainEachEntryOnce() {
    this.song("A", "A", "A", "A", "A", "A");
    this.filler(3);
    List<Entry> violations = this.violations(true);
    assertEquals(6, violations.size());
    assertEquals(6, new LinkedHashSet<Entry>(violations).size());
  }
}
