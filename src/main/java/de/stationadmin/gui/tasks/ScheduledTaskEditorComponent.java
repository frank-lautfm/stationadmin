/**
 * 
 */
package de.stationadmin.gui.tasks;

import de.stationadmin.base.tasks.ScheduledTask;

/**
 * @author korf
 *
 */
public interface ScheduledTaskEditorComponent {

  /**
   * Updates the UI with the values from the given task
   * @param task
   */
  void updateView(ScheduledTask task);
  
  /**
   * Updates the given task with the values from the UI
   * @param task
   */
  void updateTask(ScheduledTask task);

  /**
   * Checks whether the current input can be written to a task
   * 
   * @return error message or <code>null</code> if the input is valid
   */
  default String getValidationError() {
    return null;
  }
}
