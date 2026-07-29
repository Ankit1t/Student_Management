package com.sms.ui;

import com.sms.model.User;
import com.sms.service.ServiceRegistry;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Login window. Authentication runs on a background thread so the UI never
 * freezes; on success the {@link MainFrame} is opened and this window closes.
 */
public class LoginFrame extends JFrame {

    private final transient ServiceRegistry services;

    private final JTextField usernameField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JButton loginButton = new JButton("Sign In");
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);

    public LoginFrame(ServiceRegistry services) {
        super("Student Management System - Sign In");
        this.services = services;
        buildUi();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setMinimumSize(new Dimension(380, getHeight()));
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        JLabel title = new JLabel("Student Management System", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setBorder(BorderFactory.createEmptyBorder(20, 20, 4, 20));

        JLabel subtitle = new JLabel("Please sign in to continue", SwingConstants.CENTER);
        subtitle.setForeground(Color.GRAY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(0, 20, 12, 20));

        JPanel header = new JPanel(new BorderLayout());
        header.add(title, BorderLayout.CENTER);
        header.add(subtitle, BorderLayout.PAGE_END);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(8, 24, 8, 24));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 6, 6, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridx = 0;
        gc.gridy = 0;
        gc.anchor = GridBagConstraints.WEST;
        form.add(new JLabel("Username"), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        form.add(usernameField, gc);

        gc.gridx = 0;
        gc.gridy = 1;
        gc.weightx = 0;
        form.add(new JLabel("Password"), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        form.add(passwordField, gc);

        statusLabel.setForeground(new Color(0xC0392B));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 20, 4, 20));

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setBorder(BorderFactory.createEmptyBorder(4, 24, 20, 24));
        buttons.add(loginButton, BorderLayout.CENTER);

        loginButton.addActionListener(e -> attemptLogin());
        getRootPane().setDefaultButton(loginButton);

        setLayout(new BorderLayout());
        add(header, BorderLayout.PAGE_START);
        add(form, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout());
        south.add(statusLabel, BorderLayout.PAGE_START);
        south.add(buttons, BorderLayout.PAGE_END);
        add(south, BorderLayout.PAGE_END);
    }

    private void attemptLogin() {
        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();

        if (username.isEmpty() || password.length == 0) {
            statusLabel.setText("Enter both username and password.");
            return;
        }

        setBusy(true);
        statusLabel.setText(" ");

        SwingWorkers.run(
                () -> services.auth().authenticate(username, password),
                this::onLoginSuccess,
                this::onLoginError);
    }

    private void onLoginSuccess(User user) {
        setBusy(false);
        passwordField.setText("");
        MainFrame main = new MainFrame(services, user);
        main.setVisible(true);
        dispose();
    }

    private void onLoginError(Throwable t) {
        setBusy(false);
        passwordField.setText("");
        statusLabel.setText(Dialogs.friendlyMessage(t));
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        usernameField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        loginButton.setText(busy ? "Signing in..." : "Sign In");
    }
}
