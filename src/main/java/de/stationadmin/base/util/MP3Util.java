/**
 * 
 */
package de.stationadmin.base.util;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;

import de.stationadmin.base.track.DetailedTrack;

/**
 *
 * @author Frank Korf
 *
 */
public class MP3Util {

  public static DetailedTrack getTitleInformation(Tag tag) {
    if (tag == null) {
      return null;
    }
    String artist = tag.getFirst(FieldKey.ARTIST);
    String title = tag.getFirst(FieldKey.TITLE);
    String album = tag.getFirst(FieldKey.ALBUM);

    if (artist != null && !artist.trim().isEmpty()
        && title != null && !title.trim().isEmpty()) {
      DetailedTrack t = new DetailedTrack();
      t.setArtist(artist.trim());
      t.setTitle(title.trim());
      if (album != null && !album.trim().isEmpty()) {
        t.setAlbum(album.trim());
      }
      return t;
    }

    return null;
  }

  /**
   * Gets the content of all comment fields of the given file, one per line
   *
   * @return comments, or <code>null</code> if there are none or the file is not
   *         readable
   */
  public static String getComment(File file) {
    try {
      Tag tag = AudioFileIO.read(file).getTag();
      if (tag != null) {
        // there may be several comment frames, e.g. written by iTunes
        List<String> comments = new ArrayList<String>(tag.getAll(FieldKey.COMMENT));
        if (!comments.isEmpty()) {
          return String.join("\n", comments);
        }
      }
    } catch (Exception e) {
      // silently ignore unreadable files
    }
    return null;
  }

  public static DetailedTrack getTitleInformation(File file) {
    try {
      AudioFile audioFile = AudioFileIO.read(file);
      Tag tag = audioFile.getTag();
      return getTitleInformation(tag);
    } catch (Exception e) {
      // silently ignore unreadable files
    }
    return null;
  }

}
