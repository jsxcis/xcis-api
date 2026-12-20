-- XCIS notifications: rules that email or text users when a device reading crosses a threshold.
-- Run against XCIS_CENTRAL (safe to run again; it adds only what's missing):
--   mysql -u xcisdb -p XCIS_CENTRAL < /opt/tomcat/webapps/xcis-api/WEB-INF/sql/notifications.sql
--
-- Tables use latin1 to match `user` and `device`, which the foreign key and joins need.

-- One row per notification rule.
--   deviceType + metric  which reading to watch (see xcispkg.NotificationMetrics), e.g. 'Tank' + 'level'
--   deviceID             one device, or NULL for every device of that type
--   operator / threshold 'BELOW' 20 = email when the reading drops below 20 (tank level is a percentage)
--   rearmMargin          after an email, the reading must recover past threshold +/- this before it can
--                        email again (stops repeat emails while a level hovers around the threshold)
--   repeatHours          0 = email once per breach; N = remind every N hours while still breached
--   allUsers / userID    allUsers = 1 notifies every user; otherwise only userID
--   sendEmail / sendSms  how to notify: email, SMS or both (SMS only reaches users who have opted in)
CREATE TABLE IF NOT EXISTS notification_rule (
  ruleID       INT           NOT NULL AUTO_INCREMENT,
  ruleName     VARCHAR(64)   NOT NULL,
  deviceType   VARCHAR(20)   NOT NULL,
  deviceID     VARCHAR(20)   NULL,
  metric       VARCHAR(30)   NOT NULL,
  operator     VARCHAR(10)   NOT NULL DEFAULT 'BELOW',
  threshold    DECIMAL(10,2) NOT NULL,
  rearmMargin  DECIMAL(10,2) NOT NULL DEFAULT 2.00,
  repeatHours  INT           NOT NULL DEFAULT 0,
  allUsers     TINYINT(1)    NOT NULL DEFAULT 0,
  userID       VARCHAR(20)   NULL,
  sendEmail    TINYINT(1)    NOT NULL DEFAULT 1,
  sendSms      TINYINT(1)    NOT NULL DEFAULT 0,
  enabled      TINYINT(1)    NOT NULL DEFAULT 1,
  createdBy    VARCHAR(20)   NULL,
  createdAt    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updatedAt    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (ruleID),
  KEY idx_notification_rule_device (deviceType, deviceID),
  KEY idx_notification_rule_user (userID),
  CONSTRAINT fk_notification_rule_user FOREIGN KEY (userID)
    REFERENCES `user` (userID) ON DELETE CASCADE ON UPDATE CASCADE,
  -- (allUsers = 1 OR userID IS NOT NULL) is enforced in NotificationService: MariaDB
  -- doesn't allow a CHECK on a column that a cascading foreign key can change.
  CONSTRAINT chk_notification_rule_operator CHECK (operator IN ('BELOW', 'ABOVE'))
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

-- Whether each rule is currently "triggered" for each device, so a breach is emailed once
-- (plus optional reminders) rather than on every check.
CREATE TABLE IF NOT EXISTS notification_state (
  ruleID          INT           NOT NULL,
  deviceID        VARCHAR(20)   NOT NULL,
  triggered       TINYINT(1)    NOT NULL DEFAULT 0,
  lastValue       DECIMAL(10,2) NULL,
  lastNotifiedAt  DATETIME      NULL,
  lastAttemptAt   DATETIME      NULL,
  clearedAt       DATETIME      NULL,
  PRIMARY KEY (ruleID, deviceID),
  CONSTRAINT fk_notification_state_rule FOREIGN KEY (ruleID)
    REFERENCES notification_rule (ruleID) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

-- Every email and text sent (or that failed or was skipped), for the history screen and troubleshooting.
--   channel  EMAIL (email + subject) or SMS (mobile + the text, in subject)
CREATE TABLE IF NOT EXISTS notification_log (
  logID       BIGINT        NOT NULL AUTO_INCREMENT,
  ruleID      INT           NULL,
  deviceID    VARCHAR(20)   NULL,
  deviceName  VARCHAR(20)   NULL,
  userID      VARCHAR(20)   NULL,
  channel     VARCHAR(5)    NOT NULL DEFAULT 'EMAIL',
  email       VARCHAR(320)  NULL,
  mobile      VARCHAR(20)   NULL,
  subject     VARCHAR(200)  NULL,
  value       DECIMAL(10,2) NULL,
  status      VARCHAR(10)   NOT NULL,
  error       VARCHAR(500)  NULL,
  sentAt      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (logID),
  KEY idx_notification_log_sent (sentAt),
  KEY idx_notification_log_user (userID),
  KEY idx_notification_log_sms (userID, channel, sentAt),
  CONSTRAINT fk_notification_log_rule FOREIGN KEY (ruleID)
    REFERENCES notification_rule (ruleID) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

-- Each user's own notification choices. smsOptIn = 1 means the user turned on texts themselves
-- (the app lets only the user change it); smsOptInAt records when, as the record of consent.
CREATE TABLE IF NOT EXISTS notification_user (
  userID      VARCHAR(20)   NOT NULL,
  smsOptIn    TINYINT(1)    NOT NULL DEFAULT 0,
  smsOptInAt  DATETIME      NULL,
  updatedAt   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (userID),
  CONSTRAINT fk_notification_user_user FOREIGN KEY (userID)
    REFERENCES `user` (userID) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=latin1 COLLATE=latin1_swedish_ci;

-- Upgrades tables made before SMS was added (does nothing when the columns are already there).
ALTER TABLE notification_rule
  ADD COLUMN IF NOT EXISTS sendEmail TINYINT(1) NOT NULL DEFAULT 1 AFTER userID,
  ADD COLUMN IF NOT EXISTS sendSms   TINYINT(1) NOT NULL DEFAULT 0 AFTER sendEmail;
ALTER TABLE notification_log
  ADD COLUMN IF NOT EXISTS channel VARCHAR(5)  NOT NULL DEFAULT 'EMAIL' AFTER userID,
  ADD COLUMN IF NOT EXISTS mobile  VARCHAR(20) NULL AFTER email,
  ADD INDEX IF NOT EXISTS idx_notification_log_sms (userID, channel, sentAt);
