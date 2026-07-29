package com.sms.ui;

import com.sms.exception.AuthenticationException;
import com.sms.exception.DataAccessException;
import com.sms.exception.ValidationException;

import javax.swing.JOptionPane;
import java.awt.Component;

/**
 * Centralised, user-friendly dialog helpers and error-message formatting.
 * Keeps raw stack traces and SQL details out of the user's face while still
 * being informative.
 */
public final class Dialogs {

    private Dialogs() {
    }

    public static void info(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String title, String message) {
        int result = JOptionPane.showConfirmDialog(parent, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return result == JOptionPane.YES_OPTION;
    }

    /**
     * Converts an exception into a message suitable for display. Business
     * exceptions surface their content; unexpected failures get a generic
     * message (details go to the logs, not the dialog).
     */
    public static String friendlyMessage(Throwable t) {
        if (t instanceof ValidationException ve) {
            return String.join("\n", ve.getErrors());
        }
        if (t instanceof AuthenticationException) {
            return t.getMessage();
        }
        if (t instanceof DataAccessException) {
            return "A database error occurred. Please check your connection and try again.";
        }
        String msg = t.getMessage();
        return (msg == null || msg.isBlank()) ? "An unexpected error occurred." : msg;
    }
}
