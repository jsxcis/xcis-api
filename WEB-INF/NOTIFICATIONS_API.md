# XCIS Notifications API — front-end spec

Email and SMS notifications for device readings: tank level %, weather station temperature, Delta-T,
humidity and pressure, wind sensor speed, and rain gauge rain today.
A user sets up a rule such as "email me when the Pool tank drops below 20%". The server checks
readings every 60 seconds and emails and/or texts the rule's recipients.

SMS goes through ClickSend (see [SMS](#sms) below). Texts reach only users who have turned them on
for themselves, and at most `NOTIFY_SMS_DAILY_LIMIT` (default 10) texts a user a day.

## Endpoint

`POST /xcis-api/xcisnotificationrest` (GET with a body also works, like the other xcis-api endpoints)

- Body: JSON with a `req` field (see below). `Content-Type: application/json`.
- Auth: same as the other xcis-api endpoints — send the session the same way the existing
  screens do (`JSESSIONID` cookie with `withCredentials: true`, or `Authorization: Bearer <token>`).
- **Always include `"currentUserID": "<logged-in userID>"` in every request body.** While the
  server's AuthFilter is in `log` mode, a request whose session has expired falls back to this
  user (their role is looked up on the server), so the page keeps working like the others. Without
  it, an expired session gets 401.
- Success: HTTP 200, JSON with `"status":"ok"` plus the fields listed per request.
- Error: HTTP 400 (bad input, show the message to the user), 401 (not logged in → go to login),
  403 (not allowed), 404 (rule not found), 500/502 (server / email error). Body is always:
  ```json
  {"error":{"text":"threshold must be between 0% and 100%"}}
  ```
  The `text` is written for end users and can be shown as-is.

## Permissions

The logged-in user's role comes from the login response (`role`: `"Admin"` or `"User"`; compare
case-insensitively).

| | Admin | User |
|---|---|---|
| See rules | all | own rules + all-users rules |
| Create/edit/delete | any rule | only rules that email themselves |
| "All users" recipient | yes | no (hide the option) |
| Email log | all emails | emails sent to them |
| `check` | yes | no |

Each rule in a list has an `editable` boolean — use it to show/hide Edit and Delete.

## Requests

### `metrics` — what can be watched (use to build the device-type / reading dropdowns)
```json
{"req":"metrics"}
```
```json
{"status":"ok","metrics":[
  {"deviceType":"Tank","typeName":"tank","metric":"level","label":"level","unit":"%","min":0,"max":100,"operators":["BELOW","ABOVE"]},
  {"deviceType":"WSTN","typeName":"weather station","metric":"temperature","label":"temperature","unit":"°C","min":-30,"max":60,"operators":["BELOW","ABOVE"]},
  ...
]}
```
| deviceType | metric | label | unit | range |
|---|---|---|---|---|
| Tank | level | level | % | 0–100 |
| WSTN | temperature | temperature | °C | -30–60 |
| WSTN | deltaT | Delta-T | °C | 0–30 (worked out from temperature, humidity and pressure) |
| WSTN | spraying | spraying conditions | °C | band: Delta-T 2–8 °C is ideal (see below) |
| WSTN | humidity | humidity | % | 0–100 |
| WSTN | pressure | pressure | hPa | 870–1090 |
| WindSensor | windSpeed | wind speed | kts | 0–150 |
| RainGauge | rainToday | rain today | mm | 0–1000 |

`typeName` is the device type as people say it ("weather station" for WSTN). The list is defined
in `NotificationMetrics.java`; build the form from it rather than hard-coding device types.
Rules also carry `label` and `typeName` for their metric.

**Band metrics** (`spraying`) watch whether a quantity is inside a range. They also have
`choices` (`[{"operator":"ABOVE","label":"become ideal"},{"operator":"BELOW","label":"are no longer ideal"}]`),
`fixedThreshold` (0), `defaultRearmMargin` (0.5) and `band` (`{"quantity":"Delta-T","low":2,"high":8,"inside":"ideal"}`).
Show the choices instead of Below/Above and a threshold. The server always saves threshold 0: the
reading is how far Delta-T is inside the band (negative outside), so the re-arm margin is in °C.
Their rules carry `conditionLabel` ("ideal" / "not ideal"), and their emails say
"Spraying conditions at Pymble are now ideal (Delta-T 5.2°C)".

### `list` — rules
```json
{"req":"list"}
```
```json
{"status":"ok","notifications":[
  {"ruleID":1,"ruleName":"Pool level below 20%","deviceType":"Tank","deviceID":"4","deviceName":"Pool",
   "metric":"level","operator":"BELOW","threshold":20,"unit":"%","rearmMargin":2,"repeatHours":0,
   "allUsers":false,"userID":"pete","sendEmail":true,"sendSms":false,"enabled":true,"editable":true,
   "triggeredDevices":["4"],
   "createdBy":"pete","createdAt":"2026-12-07 15:00:50","updatedAt":"2026-12-07 15:00:50"}
]}
```
- `deviceID` / `deviceName` are `null` when the rule covers **every** device of that type ("All tanks").
- `userID` is `null` when `allUsers` is true.
- `triggeredDevices`: deviceIDs currently past the threshold (already emailed). Non-empty → show an alert badge.

### `get` — one rule
```json
{"req":"get","ruleID":1}
```
Returns `{"status":"ok","notification":{...same fields as list...}}`.

### `save` — create or update
Create (no `ruleID`):
```json
{"req":"save","ruleName":"Pool low","deviceType":"Tank","deviceID":"4","metric":"level",
 "operator":"BELOW","threshold":20,"rearmMargin":2,"repeatHours":0,
 "allUsers":false,"userID":"pete","sendEmail":true,"sendSms":false,"enabled":true}
```
Update: same body plus `"ruleID":1` (send all fields; omitted ones take their defaults, except
`sendEmail` / `sendSms`, which keep the rule's current choice).
Returns `{"status":"ok","notification":{...the saved rule...}}`.

| Field | Required | Default | Notes |
|---|---|---|---|
| `deviceType` | | `"Tank"` | from `metrics` |
| `metric` | | `"level"` | from `metrics` |
| `deviceID` | | all devices | omit / `""` / `null` = every device of the type |
| `operator` | | `"BELOW"` | `BELOW` or `ABOVE` |
| `threshold` | **yes** | | number within the metric's `min`–`max` (0–100 for tank %) |
| `ruleName` | | generated, e.g. "Pool level below 20%" | max 64 chars |
| `allUsers` | | `false` | admin only |
| `userID` | when `allUsers` is false | the logged-in user for non-admins | must be an existing user |
| `rearmMargin` | | `2` | after an email, the level must recover past threshold + this before it can email again |
| `repeatHours` | | `0` | 0 = one email per drop; N = reminder every N hours while still low (max 720) |
| `sendEmail` | | `true` (new rule) | email the recipients |
| `sendSms` | | `false` (new rule) | text the recipients who have turned on texts. At least one of the two must be true |
| `enabled` | | `true` | |

Booleans may be sent as `true/false`; numbers as numbers or numeric strings.
Saving an existing rule resets its triggered state (it may email again on the next check if the tank is still low).

### `delete`
```json
{"req":"delete","ruleID":1}
```
Returns `{"status":"ok","deleted":1}`.

### `log` — email and SMS history, newest first
```json
{"req":"log","limit":100}
```
```json
{"status":"ok","log":[
  {"logID":12,"ruleID":1,"deviceID":"4","deviceName":"Pool","userID":"pete","channel":"EMAIL",
   "email":"pete@example.com","mobile":null,
   "subject":"[XCIS ROSEDALE] Pool tank level is 15% (below 20%)","value":15,
   "status":"SENT","error":null,"sentAt":"2026-12-07 15:01:18"},
  {"logID":13,"ruleID":1,"deviceID":"4","deviceName":"Pool","userID":"pete","channel":"SMS",
   "email":null,"mobile":"+61412345678",
   "subject":"[XCIS ROSEDALE] Pool tank level is 15% (below 20%) at 15:01","value":15,
   "status":"SENT","error":null,"sentAt":"2026-12-07 15:01:19"}
]}
```
`channel` is `EMAIL` or `SMS`; for SMS, `subject` is the text that was sent and `mobile` the number.
`status` is `SENT`, `FAILED` (see `error`) or `SKIPPED` (`error` says why: no email address, no or
invalid mobile number, texts not turned on, daily limit reached, SMS not set up).
`ruleID` is `null` for tests and for rules since deleted. `limit` 1–500, default 100.

### `test` — send a test email to the logged-in user
```json
{"req":"test"}
```
Returns `{"status":"ok","sentTo":"pete@example.com"}`; 400 if the user has no email, 502 if sending failed.

### `check` — admin: check readings now instead of waiting up to a minute
```json
{"req":"check"}
```
Returns `{"status":"ok","sent":2}` (emails and texts sent).

## SMS

The gateway sends texts through ClickSend's REST API. Set these in `/opt/tomcat/bin/setenv.sh`
(next to the SMTP settings) and restart Tomcat:

| Variable | Notes |
|---|---|
| `CLICKSEND_USERNAME` | ClickSend account username |
| `CLICKSEND_API_KEY` | from ClickSend's API Credentials page |
| `CLICKSEND_FROM` | optional sender: a dedicated number or an ACMA-registered sender ID; unset = ClickSend's shared numbers |

Optional in `XCIS_CONFIG.txt`: `NOTIFY_SMS_DAILY_LIMIT` (texts per user per day from midnight,
default 10, 0 = no limit). Test texts count toward the limit. When a user reaches it, further texts
that day are logged as `SKIPPED` and the email (if the rule has email on) still goes.

Mobile numbers come from the user's account (`user.mobile`). Australian numbers can be saved as
`0412 345 678`, `61412345678` or `+61 412 345 678`; other countries need the `+` form. Texts are
plain characters (`°C` becomes `C`) and at most 160 characters, so each is one SMS.

### `smsSettings` — the logged-in user's SMS settings
```json
{"req":"smsSettings"}
```
```json
{"status":"ok","sms":{"mobile":"0412 345 678","smsNumber":"+61412345678","mobileValid":true,
 "smsOptIn":true,"smsOptInAt":"2026-12-20 09:30:00","dailyLimit":10,"sentToday":1,"configured":true}}
```
`configured` is false until the ClickSend settings are in place.

### `saveSmsSettings` — turn texts on or off for the logged-in user
```json
{"req":"saveSmsSettings","smsOptIn":true}
```
Returns the same `sms` object. Only users can change their own setting, so nobody is texted without
agreeing to it. Turning on needs a valid mobile number (400 otherwise).

### `testSms` — text the logged-in user a test message
```json
{"req":"testSms"}
```
Returns `{"status":"ok","sentTo":"+61412345678"}`; 400 if SMS isn't set up or there's no valid
mobile, 429 at the daily limit, 502 if ClickSend refused it.

## Data for the form's dropdowns (existing endpoints)

- Tanks: `POST /xcis-api/xcistankrest` with `{"deviceID":"","req":"all"}` → `{"tankData":[{"deviceID","deviceName","deviceLevel",...}]}`
- Users (admin only): `POST /xcis-api/xcisuserdatarest` with
  `{"req":"","state":"","selection":"All","userIDtoDelete":""}` → user list

## Suggested screens

1. **Notifications list** — table: name, device ("All tanks" when `deviceID` is null), condition
   ("below 20%"), recipient ("All users" or the userID), enabled toggle, alert badge from
   `triggeredDevices`, Edit/Delete when `editable`. Buttons: New notification, Send test email.
2. **Add/edit form** — device type (from `metrics`), device (tank dropdown + "All tanks"),
   condition (Below/Above) + threshold with the metric's `unit` and `min`/`max`, recipient
   (admins: "All users" or a user dropdown; non-admins: fixed to themselves, hide the choice),
   advanced: re-arm margin, reminder hours, enabled. Show server error `text` on save failure.
3. **History** — table from `log` with a channel icon and status chips (SENT / FAILED with error tooltip / SKIPPED).
