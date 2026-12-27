package de.stationadmin.base.playlist.shuffle;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import de.stationadmin.base.track.BasicTrack;

public class PlayoutLengthTest {

  private static BasicTrack track(int type, int length) {
    BasicTrack track = new BasicTrack();
    track.setType(type);
    track.setLength(length);
    return track;
  }

  @Test
  public void songsAreShortened() {
    assertEquals(197, PlayoutLength.of(track(BasicTrack.TYPE_MUSIC, 200), 3));
    assertEquals(0, PlayoutLength.of(track(BasicTrack.TYPE_MUSIC, 2), 3));
  }

  @Test
  public void otherTypesKeepTheirLength() {
    assertEquals(10, PlayoutLength.of(track(BasicTrack.TYPE_JINGLE, 10), 3));
    assertEquals(60, PlayoutLength.of(track(BasicTrack.TYPE_WORD, 60), 3));
    assertEquals(150, PlayoutLength.of(track(BasicTrack.TYPE_NEWS, 150), 3));
  }

  @Test
  public void zeroKeepsThePersistedLength() {
    assertEquals(200, PlayoutLength.of(track(BasicTrack.TYPE_MUSIC, 200), 0));
  }
}
