package de.stationadmin.base.playlist;

import static org.junit.Assert.assertEquals;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class ExtendedPlaylistDataTest {

  private static ExtendedPlaylistData reload(ExtendedPlaylistData data) {
    Map<String, String> map = new HashMap<String, String>();
    for (String line : data.export()) {
      String[] fields = line.split("=", 2);
      map.put(fields[0].trim(), fields[1].trim());
    }
    return ExtendedPlaylistData.create(map);
  }

  @Test
  public void compensateTrimmingIsOffByDefault() {
    assertEquals(0, reload(new ExtendedPlaylistData(1)).getCompensateTrimming());
  }

  @Test
  public void compensateTrimmingIsPersisted() {
    ExtendedPlaylistData data = new ExtendedPlaylistData(1);
    data.setCompensateTrimming(3);
    assertEquals(3, reload(data).getCompensateTrimming());
  }
}
