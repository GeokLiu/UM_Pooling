# Test day run sheet (real Android phones)

Owner: Member 6 (test lead), Member 1 (organiser). Plan: `docs/test-plan.md`. Results are copied into `evidence/test-results.md`, bugs into `BUGS.md`.

**Rules:** this repository is public. Do not write names, emails, matric numbers or phone numbers in any file. Crop or blur emails in screenshots. Never post the APK or any key in a public place. Do not send the SOS message.

| Item | Value |
|---|---|
| Date and time | [date], [start time] to [end time] (about 2.5 hours with breaks) |
| Place or call link | [fill in] |
| Test lead (writes results) | Member [ ] |
| Recorder (screenshots, screen recordings, timer) | Member [ ] |
| Build tested (commit hash) | [fill in] |
| Supabase migrations applied up to | [fill in] and `swift-worker` deployed: [yes or no] |
| Email sender working (sign-up and reset codes arrive) | [yes or no] |

## 1. Before the day

| Done | Task | Owner |
|---|---|---|
| [ ] | `main` pulled, CI green on the commit being tested | Member 1 |
| [ ] | Migrations 9 to 15 applied, `swift-worker` deployed, database tests run | Member 2 |
| [ ] | One APK built by the person who has `google-services.json` (needed for push), shared privately | Member 1 |
| [ ] | One account has the staff analyst role (set in the database, the app cannot assign it) | Member 2 |
| [ ] | Every phone: APK installed, USB debugging not needed, notifications allowed, location allowed, microphone allowed, Android version written below | Everyone |
| [ ] | `BUGS.md` and `evidence/test-results.md` open on the lead's laptop | Member 6 |
| [ ] | Chargers, mobile data on at least two phones (for timing on mobile data), a stopwatch app | Everyone |

## 2. Phones and accounts

| Phone | Member | Model and Android version | Account role | Ready |
|---|---|---|---|---|
| A | | | Driver 1 | [ ] |
| B | | | Passenger 1 | [ ] |
| C | | | Passenger 2 | [ ] |
| D | | | Driver 2 or second passenger | [ ] |
| E | | | Staff analyst | [ ] |
| F | | | Spare | [ ] |

Use each member's own verified UM account. Do not write the emails here.

## 3. Scenarios

Result column: **P** pass, **F** fail, **B** blocked. For every F or B write the bug ID from `BUGS.md`. Fill the last column with the screenshot or recording file name in `evidence/screenshots/test-day/`.

| No. | Scenario and steps | Expected | Req. | Min | Result | Bug ID | Evidence |
|---|---|---|---|---|---|---|---|
| S1 | **Sign-up and reset.** On a fresh install: try a gmail address. Register with a UM email, enter a wrong code, then the right code. Log out, tap Forgot password, enter the reset code and a new password, log in with the new one, then try the old one | Gmail refused. Wrong code refused. Verified user reaches Home. New password works, old one fails. Registering an existing email shows the "already registered" note | FR1.1, FR1.2 | 15 | | | |
| S2 | **Profile.** Open Profile. Edit name, faculty, area, role Driver, vehicle, plate (try an invalid plate first), fuel. Save an emergency contact. Close and reopen the app | Badge says Verified UM student. Invalid plate flagged. All values still there after reopening. Contact saved | FR1.3 | 10 | | | |
| S3 | **Offer and feed.** Driver (A) opens Offer a ride, sees the cap, tries a higher price, then posts. Passenger (B) opens Available Rides, filters by destination and time, sorts by nearest pickup. Save a route with the map picker | Higher price refused. Offer appears for B with CO2 on the card. Filters work. Route saved, edit and delete work | FR3.1, FR2.1, FR2.3 | 15 | | | |
| S4 | **Voice request and push.** Driver (A) saves a route near the pickup. Passenger (B) holds the mic and says "tomorrow 8am from Tiara Damansara to FSKTM, 2 seats". Check the filled fields, confirm. Time the driver's push. Repeat 20 times using the sheet in section 4 | Fields filled for review, user confirms. Driver push shows time, seats and CO2. A wrong result can be edited by hand | FR5.1, FR2.2, NFR1 | 20 | | | |
| S5 | **Booking.** Offer with 1 seat left. Passengers B and C press Confirm at the same moment (count down 3, 2, 1). Open the ticket of the winner. Repeat the winner's confirm | One booking succeeds, the other is told no seats remain. Ticket shows price, route, time, reference. A repeat does not take another seat | FR3.2 | 10 | | | |
| S6 | **Chat.** Driver and passenger exchange 3 messages each, one while the other app is in the background | Real-time delivery. Notification arrives when in background. A non-participant cannot see the chat | FR3.3 | 5 | | | |
| S7 | **Trip completion.** Driver (A) starts the trip. Passenger (B) confirms the end. Driver completes. Look at the trip-end screen, then Profile of both | Trip-end screen shows distance, passengers and CO2. Profile shows rides 1 and CO2 above 0. Tier Seedling once CO2 is 0.5 kg or more. Completing twice does not credit twice | FR3.2, FR1.3, FR5.3 | 15 | | | |
| S8 | **Ratings.** B rates A with stars and a comment. A rates B. B tries to rate A again. C (not on the trip) tries to rate A | Both ratings saved. Trust rating shown on the profile. Repeat refused. Outsider refused | FR4.3 | 10 | | | |
| S9 | **SOS.** Start a trip. Hold SOS for 3 seconds. Release early once. Open SMS, then WhatsApp. Deny location once. Close the composer without sending | Early release cancels. Message prefilled with trip details. Denied location still allows the message. Nothing is sent automatically | FR4.2 | 10 | | | |
| S10 | **Dashboard and privacy.** Commuter phone opens the dashboard. Staff phone (E) opens the staff view. Commuter tries to open the staff view | Personal CO2 and tier correct. Leaderboards show groups only, never individuals, and only groups of 5 or more. Commuter cannot reach the staff view | FR5.3, NFR2 | 10 | | | |
| S11 | **Trip record.** After S7 a participant opens the trip record. A non-participant tries | Participant sees trip ID, plate, zones, times. Outsider sees nothing. If there is no screen for this, mark B and tell Member 6 | FR4.1 | 5 | | | |

## 4. NFR1 notification timing (from S4)

Start the stopwatch when the passenger presses Confirm. Stop it when the notification appears on the driver's phone. Use mobile data on one of the phones.

| Run | Seconds | Run | Seconds |
|---|---|---|---|
| 1 | | 11 | |
| 2 | | 12 | |
| 3 | | 13 | |
| 4 | | 14 | |
| 5 | | 15 | |
| 6 | | 16 | |
| 7 | | 17 | |
| 8 | | 18 | |
| 9 | | 19 | |
| 10 | | 20 | |

Median: [ ] s    95th percentile: [ ] s    Worst: [ ] s    Target: under 5 s. Network: [Wi-Fi or mobile data]

## 5. NFR1 screen load times

Time from tapping to content visible, in seconds. 10 runs per screen on one phone, then the median.

| Screen | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | Median | Under 3 s |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Home | | | | | | | | | | | | |
| Available Rides | | | | | | | | | | | | |
| Offer details | | | | | | | | | | | | |
| Ticket | | | | | | | | | | | | |
| Profile | | | | | | | | | | | | |
| Dashboard | | | | | | | | | | | | |

## 6. Quick security checks (NFR2)

| Check | Result | Bug ID |
|---|---|---|
| A new account that has not entered its code cannot reach Home | | |
| Signed-out phone cannot open a booking or ticket link | | |
| One user cannot see another user's ticket or chat by any screen | | |
| A commuter account cannot open the staff view | | |

## 7. Accessibility and device checks

| Check | Phone and version | Result | Notes |
|---|---|---|---|
| Dark mode on Home, Booking, Profile | | | |
| Malay language on Home and Profile | | | |
| Font size 160 percent on Booking | | | |
| TalkBack reads the Confirm button | | | |

## 8. Logging a bug in the moment

Add one row to `BUGS.md`: ID, found by (member number), date, requirement, steps, expected, actual, owner, priority. Priority: **High** = crash, cannot demo, data or security problem. **Medium** = wrong result with a workaround. **Low** = cosmetic. High bugs must be fixed before the feature freeze on Sun 20 Dec and retested.

## 9. After the day

- [ ] Lead copies the results into `evidence/test-results.md` (every row filled, no NOT RUN left for what was tested).
- [ ] Screenshots saved in `evidence/screenshots/test-day/`, emails cropped.
- [ ] `BUGS.md` has every failure with an owner and priority.
- [ ] Owners fix High bugs by Sun 20 Dec. Retest on Mon 21 Dec.
- [ ] `TASKS.md`: untick any requirement that failed, tick FR1.2 and FR4.1 only if they passed.
- [ ] Note what was NOT tested and why in `evidence/test-results.md`.

## 10. User test sign-up sheet

Used for the 8 to 10 sessions (Mon 14 to Wed 23 Dec). Script: `docs/usability-script.md`. Use participant IDs only. No names or contact details here.

| Slot (date, time, place) | Member bringing | Participant ID | Group (off campus, college, staff, international, driver) | Moderator | Note-taker | Done |
|---|---|---|---|---|---|---|
| | | P01 | | | | [ ] |
| | | P02 | | | | [ ] |
| | | P03 | | | | [ ] |
| | | P04 | | | | [ ] |
| | | P05 | | | | [ ] |
| | | P06 | | | | [ ] |
| | | P07 | | | | [ ] |
| | | P08 | | | | [ ] |
| | | P09 | | | | [ ] |
| | | P10 | | | | [ ] |

Mix to aim for: at least 3 off-campus residents, 3 college residents, 1 international student, 1 staff member, and 2 people who would drive.
