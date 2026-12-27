/**
 *
 */
package de.stationadmin.gui.tasks.editor;

import java.awt.Color;
import java.awt.Component;
import java.util.Collections;
import java.util.List;

import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;

import de.stationadmin.base.playlist.Playlist;
import de.stationadmin.base.playlist.Playlist.PlaylistType;
import de.stationadmin.base.playlist.PlaylistNameCompator;
import de.stationadmin.base.playlist.PlaylistRegistry;
import de.stationadmin.gui.TextProvider;

/**
 * Selection of the online playlist a task refers to by name. Never preselects a playlist: if the
 * referenced playlist does not exist, the selection stays empty and the missing name is displayed.
 *
 * @author korf
 */
class PlaylistComboBox extends JComboBox<Playlist> {
  private static final long serialVersionUID = -2614893174935513286L;

  private PlaylistRegistry playlistRegistry;
  private String missingName;

  PlaylistComboBox(PlaylistRegistry playlistRegistry, final TextProvider textProvider) {
    super();
    this.playlistRegistry = playlistRegistry;
    this.setRenderer(new DefaultListCellRenderer() {
      private static final long serialVersionUID = 4301457720318394870L;

      @Override
      public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
        if (value == null && missingName != null) {
          setText(textProvider.getString("tasks.editor.playlist.not_found", missingName));
          setForeground(Color.RED);
        }
        return c;
      }
    });
    this.showPlaylist(null);
  }

  /**
   * Reloads the available playlists and selects the one with the given name
   *
   * @param name playlist name or <code>null</code> to clear the selection
   */
  void showPlaylist(String name) {
    List<Playlist> playlists = this.playlistRegistry.getPlaylists(PlaylistType.ONLINE);

    // same matching as used on task execution: case is ignored
    Playlist selected = null;
    for (Playlist playlist : playlists) {
      if (name != null && name.equalsIgnoreCase(playlist.getName())) {
        selected = playlist;
      }
    }
    this.missingName = selected == null ? name : null;

    Collections.sort(playlists, new PlaylistNameCompator());
    this.setModel(new DefaultComboBoxModel<Playlist>(playlists.toArray(new Playlist[playlists.size()])));
    this.setSelectedItem(selected);
  }

  /**
   * @return name of the selected playlist or <code>null</code> if none is selected
   */
  String getSelectedPlaylistName() {
    Playlist playlist = (Playlist) this.getSelectedItem();
    return playlist != null ? playlist.getName() : null;
  }
}
