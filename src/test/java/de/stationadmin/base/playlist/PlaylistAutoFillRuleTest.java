package de.stationadmin.base.playlist;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import de.stationadmin.base.track.TrackRegistry;

public class PlaylistAutoFillRuleTest {

  private static Playlist createPlaylist() {
    Playlist playlist = new Playlist(new TrackRegistry());
    playlist.setId(1);
    playlist.setName("test");
    return playlist;
  }

  private static Playlist reload(Playlist source) {
    Playlist copy = new Playlist(new TrackRegistry());
    copy.setProperties(source.getProperties());
    return copy;
  }

  private static AutoFillRule createDisabledRule() {
    AutoFillRule rule = new AutoFillRule();
    rule.setSourceTags(new String[] { "rock", "pop" });
    rule.setSourcePlaylists(new int[] { 2 });
    rule.setIncludeNews(true);
    return rule;
  }

  @Test
  public void settingsOfDisabledRuleArePersisted() {
    Playlist playlist = createPlaylist();
    playlist.setAutoFillRule(createDisabledRule());

    AutoFillRule rule = reload(playlist).getAutoFillRule();

    assertFalse(rule.isEnabled());
    assertArrayEquals(new String[] { "rock", "pop" }, rule.getSourceTags());
    assertArrayEquals(new int[] { 2 }, rule.getSourcePlaylists());
    assertTrue(rule.isIncludeNews());
  }

  @Test
  public void defaultRuleIsNotPersisted() {
    for (String property : createPlaylist().getProperties()) {
      assertFalse(property.startsWith("autoFill"));
    }
  }

  @Test
  public void missingServerRuleDisablesRuleButKeepsSettings() {
    Playlist playlist = createPlaylist();
    AutoFillRule local = createDisabledRule();
    local.setEnabled(true);
    playlist.setAutoFillRule(local);

    playlist.applyServerAutoFillRule(null);

    assertFalse(playlist.getAutoFillRule().isEnabled());
    assertArrayEquals(new String[] { "rock", "pop" }, playlist.getAutoFillRule().getSourceTags());
  }
}
