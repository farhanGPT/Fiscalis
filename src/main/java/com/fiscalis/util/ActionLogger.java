package com.fiscalis.util;

import com.fiscalis.dao.DataAccessException;
import com.fiscalis.dao.UserDAO;

/**
 * Writes the action_log (who did what, and for which client). GRASP: Pure Fabrication.
 * A logging failure must never break the user's action, so it is only reported on stderr.
 */
public class ActionLogger {

    private final UserDAO userDAO;

    public ActionLogger(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public void log(String userId, String actingForId, String action) {
        try {
            userDAO.logAction(userId, actingForId, action);
        } catch (DataAccessException e) {
            System.err.println("Could not write action log: " + e.getMessage());
        }
    }
}
