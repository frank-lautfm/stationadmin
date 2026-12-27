package de.stationadmin.base.playlist.shuffle;

import de.stationadmin.base.track.BasicTrack;

/**
 * Estimates how long a track is on air. laut.fm removes silence at the end of
 * songs, so a song plays shorter than its persisted length. Without
 * compensation generated playlists can be too short and the first tracks would
 * be repeated.
 * 
 * @author Frank Korf
 */
final class PlayoutLength {

  private PlayoutLength() {
  }

  /**
   * @param trimmedSeconds seconds assumed to be removed from each song
   * @return playout length in seconds. Only songs are shortened, jingles,
   *         moderations and news keep their persisted length.
   */
  static int of(BasicTrack track, int trimmedSeconds) {
    if (track.getType() == BasicTrack.TYPE_MUSIC) {
      return Math.max(0, track.getLength() - trimmedSeconds);
    }
    return track.getLength();
  }
}
