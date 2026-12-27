package de.stationadmin.gui.playlist.config;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;

import org.junit.Test;

import de.stationadmin.base.playlist.Playlist;
import de.stationadmin.base.playlist.ShuffleScriptMeta;
import de.stationadmin.base.playlist.profile.PlaylistProfile;
import de.stationadmin.base.track.TrackRegistry;

public class PlaylistConfigurationModelTest {

  private static boolean autoFillEnabledAfterSwitch(TrackOrderOption from, TrackOrderOption to) {
    Playlist playlist = new Playlist(new TrackRegistry());
    playlist.setShuffle(from == TrackOrderOption.SHUFFLE_SERVER);
    playlist.setLocalShuffleAllowed(from == TrackOrderOption.SHUFFLE_LOCAL);
    playlist.getAutoFillRule().setEnabled(true);

    PlaylistConfigurationModel model = new PlaylistConfigurationModel(playlist, null, null, new ArrayList<ShuffleScriptMeta>(), new ArrayList<PlaylistProfile>(),
        null);
    // the dialog registers this model before the user can change anything, which determines the commit order
    model.getBufferedModel("shuffle");

    model.getTrackOrderType().setValue(to);
    model.triggerCommit();

    return playlist.getAutoFillRule().isEnabled();
  }

  @Test
  public void autoFillStaysEnabledWhenSwitchingFromServerToLocalShuffle() {
    assertEquals(true, autoFillEnabledAfterSwitch(TrackOrderOption.SHUFFLE_SERVER, TrackOrderOption.SHUFFLE_LOCAL));
  }

  @Test
  public void autoFillStaysEnabledWhenSwitchingFromLocalToServerShuffle() {
    assertEquals(true, autoFillEnabledAfterSwitch(TrackOrderOption.SHUFFLE_LOCAL, TrackOrderOption.SHUFFLE_SERVER));
  }

  @Test
  public void autoFillIsDisabledWhenSwitchingToManualOrder() {
    assertEquals(false, autoFillEnabledAfterSwitch(TrackOrderOption.SHUFFLE_SERVER, TrackOrderOption.MANUAL));
    assertEquals(false, autoFillEnabledAfterSwitch(TrackOrderOption.SHUFFLE_LOCAL, TrackOrderOption.MANUAL));
  }
}
