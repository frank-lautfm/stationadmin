/**
 *
 */
package de.stationadmin.base.track.upload;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONTokener;

/**
 * Extracts the tags of a track from the comment field of an uploaded file. Two
 * formats are supported:
 * <ul>
 * <li><code>[LFMUPLOAD tags=["tag1", "tag2"]]</code> - may appear anywhere in
 * the comment, the tags are given as a JSON array. Other options like
 * <code>p=true</code> are ignored.</li>
 * <li><code>tags=tag1, tag2</code> - has to be at the beginning of a line, the
 * rest of the line is a comma separated list of tags. A comma does not separate
 * tags if it is part of the name of an existing tag.</li>
 * </ul>
 * If a comment contains the first format, the second one is ignored.
 *
 * @author Frank Korf
 */
public class UploadTagParser {
  private static final Logger log = LogManager.getLogger(UploadTagParser.class);

  /** Value of an option: quoted string, list or plain word */
  private static final String VALUE = "(?:\"(?:[^\"\\\\]|\\\\.)*\"|\\[[^\\]]*\\]|[^\\s\\]\"\\[]*)";
  /** Matches up to the tag list, skipping any other options */
  private static final Pattern LFMUPLOAD = Pattern.compile(
      "\\[LFMUPLOAD(?:\\s+(?!tags\\s*=)[^\\s=\\]]+(?:\\s*=\\s*" + VALUE + ")?)*\\s+tags\\s*=\\s*(?=\\[)", Pattern.CASE_INSENSITIVE);
  private static final Pattern SIMPLE = Pattern.compile("^[ \\t]*tags[ \\t]*=([^\\r\\n]*)", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);

  /** Existing tag names, accessible by their normalized form */
  private final Map<String, String> existingTags = new HashMap<String, String>();

  /**
   * @param existingTags
   *          names of the tags that exist already
   */
  public UploadTagParser(Collection<String> existingTags) {
    for (String tag : existingTags) {
      this.existingTags.put(normalize(tag), tag);
    }
  }

  /**
   * Gets the tags that are defined in the given comment. Names of existing tags
   * are returned with their existing spelling.
   *
   * @param comment
   *          content of the comment field, may be <code>null</code>
   * @return tags without duplicates, empty if the comment defines no tags
   */
  public List<String> parse(String comment) {
    Map<String, String> tags = new LinkedHashMap<String, String>();
    if (comment != null) {
      Matcher lfmUpload = LFMUPLOAD.matcher(comment);
      if (lfmUpload.find()) {
        this.parseJson(comment.substring(lfmUpload.end()), tags);
      } else {
        Matcher simple = SIMPLE.matcher(comment);
        while (simple.find()) {
          this.parseList(simple.group(1), tags);
        }
      }
    }
    return new ArrayList<String>(tags.values());
  }

  private void parseJson(String json, Map<String, String> tags) {
    try {
      JSONArray array = new JSONArray(new JSONTokener(json));
      for (int i = 0; i < array.length(); i++) {
        this.addTag(array.getString(i), tags);
      }
    } catch (JSONException e) {
      log.warn("Invalid tag list in comment: " + json, e);
    }
  }

  private void parseList(String list, Map<String, String> tags) {
    String[] parts = list.split(",", -1);
    int start = 0;
    while (start < parts.length) {
      // prefer the longest sequence of parts that forms an existing tag
      int end = parts.length;
      while (end > start + 1 && !this.existingTags.containsKey(normalize(join(parts, start, end)))) {
        end--;
      }
      this.addTag(join(parts, start, end), tags);
      start = end;
    }
  }

  private void addTag(String tag, Map<String, String> tags) {
    String name = tag.trim();
    if (name.length() > 0 && !tags.containsKey(normalize(name))) {
      String key = normalize(name);
      tags.put(key, this.existingTags.containsKey(key) ? this.existingTags.get(key) : name);
    }
  }

  private static String join(String[] parts, int start, int end) {
    StringBuilder joined = new StringBuilder(parts[start]);
    for (int i = start + 1; i < end; i++) {
      joined.append(',').append(parts[i]);
    }
    return joined.toString();
  }

  /** Ignore case and white space around commas when comparing tag names */
  private static String normalize(String tag) {
    return tag.trim().replaceAll("\\s*,\\s*", ",").toLowerCase();
  }

}
