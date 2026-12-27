/**
 * 
 */
package de.stationadmin.base.playlist.validation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import de.stationadmin.base.playlist.Playlist;
import de.stationadmin.base.playlist.Playlist.Entry;
import de.stationadmin.base.track.BasicTrack;

/**
 * Checks a playlist for violations of the GVL rules:
 * <p>
 * "Der Webcaster darf innerhalb von drei Stunden seines Programms nicht übertragen: 
 * <p>
 * (a) mehr als drei verschiedene Titel von einem bestimmten Album, davon nicht mehr als 
 * zwei Titel aufeinanderfolgend; oder 
 * <br>
 * (b) mehr als vier verschiedene Titel eines bestimmten Künstlers oder einer Compilation 
 * von Musiktiteln, davon nicht mehr als drei aufeinanderfolgend.“
 * <p>
 * Notice that only rule b) can be checked - album information is not available in playlists.
 * 
 * @author Frank Korf
 */
public class GVLValidator implements PlaylistValidator {

  /** Separators between artists, besides "feat". Word separators must be delimited by whitespace/brackets. */
  private static final Pattern ARTIST_SEPARATOR = Pattern
      .compile("(?<=[\\s(\\[])(?:feat\\.|feat|ft\\.|ft|featuring|vs\\.|vs|x)(?=[\\s)\\]]|$)|[,&]", Pattern.CASE_INSENSITIVE);

  private static final int MAX_IN_ROW = 3;
  private static final int MAX_IN_10_TRACKS = 4;
  private static final int TRACK_WINDOW = 10;
  private static final int MAX_IN_3_HOURS = 6;
  private static final int THREE_HOURS = 3 * 60 * 60;
  /** Moderation tracks longer than this (seconds) interrupt an artist row. */
  private static final int MODERATION_BREAK_SECONDS = 60;

  /**
   * @see de.stationadmin.base.playlist.validation.PlaylistValidator#validate(de.stationadmin.base.playlist.Playlist,
   *      java.util.List)
   */
  @Override
  public boolean validate(Playlist playlist, List<Entry> violations) {
    return this.validate(playlist, violations, true);
  }

  public boolean validate(Playlist playlist, List<Entry> violations, boolean checkRollover) {
    if (playlist.isShuffle()) {
      return true;
    }
    List<Item> items = this.buildItems(playlist, checkRollover ? 2 : 1);
    Map<String, List<Item>> byArtist = new LinkedHashMap<String, List<Item>>();
    for (Item item : items) {
      for (String artist : item.artists) {
        List<Item> list = byArtist.get(artist);
        if (list == null) {
          list = new ArrayList<Item>();
          byArtist.put(artist, list);
        }
        list.add(item);
      }
    }

    Set<Entry> violating = new LinkedHashSet<Entry>();
    for (List<Item> list : byArtist.values()) {
      this.check(list, violating);
    }
    violations.addAll(violating);
    return violating.isEmpty();
  }

  private void check(List<Item> list, Set<Entry> violating) {
    int runStart = 0;
    for (int i = 0; i < list.size(); i++) {
      Item cur = list.get(i);
      if (i > 0) {
        Item prev = list.get(i - 1);
        if (prev.segment != cur.segment || cur.seq != prev.seq + 1) {
          runStart = i;
        }
      }
      if (i - runStart + 1 > MAX_IN_ROW) {
        flag(list, runStart, i, violating);
      }
      int n10 = MAX_IN_10_TRACKS;
      if (i >= n10 && cur.seq - list.get(i - n10).seq < TRACK_WINDOW) {
        // more than 4 tracks within 10 tracks
        flag(list, i - n10, i, violating);
      }
      int n3h = MAX_IN_3_HOURS;
      if (i >= n3h && cur.start - list.get(i - n3h).start < THREE_HOURS) {
        // more than 6 tracks within 3 hours
        flag(list, i - n3h, i, violating);
      }
    }
  }

  private void flag(List<Item> list, int from, int to, Set<Entry> violating) {
    for (int i = from; i <= to; i++) {
      violating.add(list.get(i).entry);
    }
  }

  private List<Item> buildItems(Playlist playlist, int passes) {
    List<Item> items = new ArrayList<Item>();
    int time = 0;
    int segment = 0;
    int seq = 0;
    for (int pass = 0; pass < passes; pass++) {
      for (Entry entry : playlist.getEntries()) {
        BasicTrack track = playlist.getTrackRegistry().getTrack(entry.getTrackId());
        if (track == null) {
          continue;
        }
        if (track.getType() == BasicTrack.TYPE_MUSIC && track.getArtist() != null) {
          Set<String> artists = splitArtists(track.getArtist());
          if (!artists.isEmpty()) {
            items.add(new Item(entry, time, seq++, segment, artists));
          }
        } else if ((track.getType() == BasicTrack.TYPE_WORD || track.getType() == BasicTrack.TYPE_NEWS)
            && track.getLength() > MODERATION_BREAK_SECONDS) {
          segment++;
        }
        time += track.getLength();
      }
    }
    return items;
  }

  /**
   * Splits an artist string into the normalized names of the individual artists.
   */
  static Set<String> splitArtists(String artist) {
    Set<String> result = new LinkedHashSet<String>();
    for (String part : ARTIST_SEPARATOR.split(artist)) {
      String normalized = normalize(part);
      if (normalized.length() > 0) {
        result.add(normalized);
      }
    }
    if (result.isEmpty()) {
      String normalized = normalize(artist);
      if (normalized.length() > 0) {
        result.add(normalized);
      }
    }
    return result;
  }

  /**
   * Lower case, non-alphanumeric characters stripped - unless the name consists of such characters only.
   */
  static String normalize(String name) {
    String lower = name.toLowerCase().trim();
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < lower.length(); i++) {
      char c = lower.charAt(i);
      if (Character.isLetterOrDigit(c)) {
        sb.append(c);
      }
    }
    return sb.length() > 0 ? sb.toString() : lower.replaceAll("\\s+", "");
  }

  private static class Item {
    private final Entry entry;
    private final int start;
    private final int seq;
    private final int segment;
    private final Set<String> artists;

    Item(Entry entry, int start, int seq, int segment, Set<String> artists) {
      this.entry = entry;
      this.start = start;
      this.seq = seq;
      this.segment = segment;
      this.artists = artists;
    }
  }

}
