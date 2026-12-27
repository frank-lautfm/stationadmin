package de.stationadmin.base.track.upload;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

/**
 * Unit tests for {@link UploadTagParser}.
 */
public class UploadTagParserTest {

  private static List<String> parse(String comment, String... existingTags) {
    return new UploadTagParser(Arrays.asList(existingTags)).parse(comment);
  }

  private static void assertTags(List<String> actual, String... expected) {
    assertEquals(Arrays.asList(expected), actual);
  }

  @Test
  public void noTags() {
    assertEquals(Collections.emptyList(), parse(null));
    assertEquals(Collections.emptyList(), parse(""));
    assertEquals(Collections.emptyList(), parse("Just a comment, nothing else"));
    assertEquals(Collections.emptyList(), parse("tags="));
    assertEquals(Collections.emptyList(), parse("hashtags=a, b"));
    assertEquals(Collections.emptyList(), parse("We use tags=a, b"));
  }

  @Test
  public void lfmUploadFormat() {
    assertTags(parse("[LFMUPLOAD tags=[\"tag1\", \"tag2\"]]"), "tag1", "tag2");
  }

  @Test
  public void lfmUploadFormatWithinOtherText() {
    assertTags(parse("Ripped by X [LFMUPLOAD tags=[\"tag1\"]] enjoy"), "tag1");
  }

  @Test
  public void lfmUploadFormatIgnoresOtherOptions() {
    assertTags(parse("[LFMUPLOAD p=true tags=[\"tag1\"]]:"), "tag1");
    assertTags(parse("[LFMUPLOAD tags=[\"tag1\"] p=true]"), "tag1");
    assertTags(parse("[LFMUPLOAD p=true flag name=\"a ] b\" list=[\"x\"] tags=[\"tag1\"] q=1]"), "tag1");
    assertEquals(Collections.emptyList(), parse("[LFMUPLOAD p=true] other tags=[\"tag1\"]"));
  }

  @Test
  public void lfmUploadFormatKeepsCommasAndBrackets() {
    assertTags(parse("[LFMUPLOAD tags=[\"A, B und C\", \"[x]\"]]"), "A, B und C", "[x]");
  }

  @Test
  public void lfmUploadFormatWithEmptyOrInvalidList() {
    assertEquals(Collections.emptyList(), parse("[LFMUPLOAD tags=[]]"));
    assertEquals(Collections.emptyList(), parse("[LFMUPLOAD tags=[\"tag1\", "));
  }

  @Test
  public void lfmUploadFormatTakesPrecedence() {
    assertTags(parse("tags=a\n[LFMUPLOAD tags=[\"b\"]]"), "b");
  }

  @Test
  public void simpleFormat() {
    assertTags(parse("tags=tag1, tag2"), "tag1", "tag2");
    assertTags(parse("  TAGS = tag1 ,, tag2, "), "tag1", "tag2");
  }

  @Test
  public void simpleFormatEndsAtLineEnd() {
    assertTags(parse("first line\r\ntags=a, b\r\nlast, line"), "a", "b");
  }

  @Test
  public void existingTagWithCommaIsOneTag() {
    assertTags(parse("tags=A, B und C", "A, B und C"), "A, B und C");
  }

  @Test
  public void commaSeparatesIfNoSuchTagExists() {
    assertTags(parse("tags=A, B und C"), "A", "B und C");
    assertTags(parse("tags=A, B und C", "A", "B und C"), "A", "B und C");
  }

  @Test
  public void existingTagWithCommaWithinList() {
    assertTags(parse("tags=x, A, B und C, y", "A, B und C"), "x", "A, B und C", "y");
  }

  @Test
  public void longestExistingTagWins() {
    assertTags(parse("tags=a, b, c", "a, b", "a, b, c"), "a, b, c");
    assertTags(parse("tags=a, b, d", "a, b", "a, b, c"), "a, b", "d");
  }

  @Test
  public void existingSpellingIsUsed() {
    assertTags(parse("tags=rock, a,b", "Rock", "A, B"), "Rock", "A, B");
    assertTags(parse("[LFMUPLOAD tags=[\"rock\"]]", "Rock"), "Rock");
  }

  @Test
  public void duplicatesAreRemoved() {
    assertTags(parse("tags=a, A, b\ntags=b"), "a", "b");
  }

}
