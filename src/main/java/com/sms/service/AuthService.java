package com.sms.service;

import com.sms.config.AppConfig;
import com.sms.dal.Db;
import com.sms.dal.UserDAO;
import com.sms.exception.AuthenticationException;
import com.sms.model.AuditAction;
import com.sms.model.Role;
import com.sms.model.User;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Authentication and account-security service.
 *
 * <ul>
 *   <li>Passwords are verified with BCrypt ({@code jBCrypt}). Plaintext is
 *       never stored or logged.</li>
 *   <li>Repeated failed logins increment a counter; once the configured
 *       threshold is reached the account is locked for a configurable window.</li>
 *   <li>A generic error message is returned for both unknown users and bad
 *       passwords to avoid user enumeration, and a dummy hash check is run for
 *       unknown users to keep response timing consistent.</li>
 * </ul>
 */
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String ENTITY = "User";
    private static final String GENERIC_FAILURE = "Invalid username or password.";

    /** A valid BCrypt hash of a random value, used to burn time on unknown users. */
    private static final String DUMMY_HASH =
            "$2a$12$C6UzMDM.H6dfI/f/IKcEeO3zY9v3Uu4b5a8b9c0d1e2f3g4h5i6j7";

    private final UserDAO userDAO;
    private final AuditService auditService;
    private final int bcryptCost;
    private final int maxAttempts;
    private final int lockoutMinutes;

    public AuthService(UserDAO userDAO, AuditService auditService) {
        this.userDAO = userDAO;
        this.auditService = auditService;
        AppConfig cfg = AppConfig.get();
        this.bcryptCost = cfg.getInt("security.bcrypt.cost", 12);
        this.maxAttempts = cfg.getInt("security.lockout.maxAttempts", 5);
        this.lockoutMinutes = cfg.getInt("security.lockout.minutes", 15);
    }

    /**
     * Authenticates a user.
     *
     * @return the authenticated {@link User}
     * @throws AuthenticationException if the credentials are invalid, or the
     *                                 account is locked or disabled
     */
    public User authenticate(String username, char[] password) {
        if (username == null || username.isBlank() || password == null || password.length == 0) {
            throw new AuthenticationException(GENERIC_FAILURE);
        }

        try {
            return Db.inTransaction(conn -> {
                Optional<User> maybeUser = userDAO.findByUsername(conn, username.trim());

                if (maybeUser.isEmpty()) {
                    // Constant-time-ish: still perform a hash check, then fail.
                    BCrypt.checkpw(new String(password), DUMMY_HASH);
                    throw new AuthenticationException(GENERIC_FAILURE);
                }

                User user = maybeUser.get();

                if (!user.active()) {
                    throw new AuthenticationException("This account is disabled. Contact an administrator.");
                }
                if (user.isLocked()) {
                    throw new AuthenticationException("Account locked due to failed attempts. Try again later.");
                }

                if (BCrypt.checkpw(new String(password), user.passwordHash())) {
                    userDAO.resetLoginState(conn, user.userId());
                    auditService.record(conn, user.username(), AuditAction.LOGIN, ENTITY,
                            user.userId(), "Successful login");
                    log.info("User '{}' authenticated", user.username());
                    return user;
                }

                handleFailedAttempt(conn, user);
                throw new AuthenticationException(GENERIC_FAILURE);
            });
        } finally {
            // Best-effort scrub of the plaintext password from memory.
            java.util.Arrays.fill(password, '\0');
        }
    }

    private void handleFailedAttempt(java.sql.Connection conn, User user) throws java.sql.SQLException {
        int attempts = user.failedAttempts() + 1;
        LocalDateTime lockedUntil = null;
        if (attempts >= maxAttempts) {
            lockedUntil = LocalDateTime.now().plusMinutes(lockoutMinutes);
            log.warn("User '{}' locked out after {} failed attempts", user.username(), attempts);
        }
        userDAO.updateLoginFailure(conn, user.userId(), attempts, lockedUntil);
        auditService.record(conn, user.username(), AuditAction.LOGIN_FAILED, ENTITY, user.userId(),
                "Failed login attempt #" + attempts + (lockedUntil != null ? " (account locked)" : ""));
    }

    /**
     * Creates the default administrator if the users table is empty. The
     * password is hashed at runtime, so the stored value is always a valid
     * BCrypt hash (unlike a hard-coded seed).
     */
    public void ensureDefaultAdmin() {
        AppConfig cfg = AppConfig.get();
        String username = cfg.getString("admin.default.username", "admin");
        String password = cfg.getString("admin.default.password", "Admin@123");
        String fullName = cfg.getString("admin.default.fullName", "System Administrator");

        Db.inTransaction(conn -> {
            if (userDAO.count(conn) > 0) {
                return null;
            }
            String hash = BCrypt.hashpw(password, BCrypt.gensalt(bcryptCost));
            User admin = new User(null, username, hash, fullName, Role.ADMIN,
                    true, 0, null, null);
            User created = userDAO.insert(conn, admin);
            log.info("Seeded default administrator '{}' (id={}). CHANGE THIS PASSWORD.",
                    created.username(), created.userId());
            return created;
        });
    }

    /** Hashes a plaintext password with the configured cost. Exposed for user management. */
    public String hashPassword(String plaintext) {
        return BCrypt.hashpw(plaintext, BCrypt.gensalt(bcryptCost));
    }
}
