# Device test checklist

Things the unit tests and renders cannot prove. There is no emulator image on the dev machine, so
these need a real phone. **Updated in every batch**; each item says which batch added it.
Mark each one `[x] pass` or `[!] fail` and write what you saw next to it.

## Setup

| Need | How |
|---|---|
| Debug build on the phone | USB debugging on, then `./gradlew installDebug` from `STREAM/` |
| Release build (R8) | `assembleRelease` makes an **unsigned** APK. Sign it with your own test keystore (for example `apksigner sign`) before installing. The debug build is not enough for GEN-4. |
| Patient test account | Has at least 2 assigned exercises and a linked therapist (live Supabase). Also keep one patient with **no** linked therapist (for CONV-1). |
| Font size 1.3 / 2.0 | `adb shell settings put system font_scale 1.3` (or `2.0`). Reset with `1.0`. Or: Settings → Accessibility → Display size and text → Font size. |
| Filipino phone | Settings → System → Languages → add Filipino. Switch back to English afterwards. |
| Reset the camera permission | Uninstall and reinstall (guaranteed). Or `adb shell pm clear com.tech.stream` (also signs you out). |
| Navigation style | Settings → System → Navigation mode: test both **gesture** and **3-button**. |

---

## Exercise Session (live camera)

### SES-1 Emergency strip and Call 911 hand-off (B1)
1. Sign in as the patient. Home → pick an exercise → **Start Session**. Allow the camera.
2. Look at the dark panel under the camera.
3. Tap **Call 911**.
4. Press Back to return to STREAM.

**Expected:** the panel shows the red strip ("Stop if you feel pain or dizziness." and the Filipino line) and a blue **Call 911 / Tawagan ang 911** button. Tapping it opens the phone's **dialer with 911 typed in, and does not start calling**. Back returns to the session. Note whether the timer and tracking kept running while the dialer was open: ______

### SES-2 Panel layout at each font size (B2 measured it; B3a fixed it)
For each of font 1.0, 1.3 and 2.0 (see Setup), with a normal exercise and, if you have one, an exercise that says "Automatic rep counting isn't available":
1. Start a session. Look at the camera area and the panel under it.
2. Note roughly how much of the screen height the camera takes: ______

**Expected (B3a):**
- **Pause** and **Finish** are always fully visible at the bottom, never cut off, and their words are never split across two lines ("Savin / g..."). At font 1.3 and 2.0 they are stacked: Pause above Finish, each full width.
- The camera takes **at least 40%** of the screen height (the panel never takes more than 60%).
- At font 1.0 and 1.3 the red strip shows the sentence in English **and** Filipino. At font 2.0 it shows **one** sentence (in the phone's language). At every size it has the **Call 911** button, fully visible.
- Anything that does not fit above the buttons can be scrolled (drag up and down inside the dark panel).

### SES-2b Panel scrolling at 2.0 (B3a)
1. Font 2.0. Start a session, then drag your finger up and down on the dark panel above Pause/Finish.

**Expected:** the content above the buttons scrolls; **Pause and Finish do not move**. A drag on the panel never moves or pauses the camera. If the rep counter ("4 / 10 reps") is not visible without scrolling at 2.0, note it: ______

### SES-2c Saving and error banners over the camera (B3a)
1. Start a session. Turn on airplane mode, tap **Finish**.
2. Look at the screen, then turn airplane mode off and tap **Finish** again.
3. Repeat at font 2.0.

**Expected:** "Saving session..." and the error message ("Can't reach the server. Check your connection.") appear in a **dark box over the camera**, just under the Back button and the timer, **not** in the panel. The Back button and the timer stay visible and tappable. At font 2.0 a long message may need a short scroll inside the box; its first line is always visible. While saving, Pause and Finish look dimmed (known: the dimmed buttons are hard to see, tracked for a later batch). After reconnecting, Finish works.

### SES-2d Pose skeleton lines up with the body (B3a)
The camera area is smaller now (it can be as small as 40% of the screen), and the drawn skeleton is stretched over whatever size the camera area is. The live preview is cropped to fill that area. If the two do not match, the lines end up offset from the body.
Do this at **font 1.0** and again at **font 2.0**, with an exercise that counts reps automatically:
1. Start a session. Stand about 1.5 m from the phone so your head, shoulders, both arms and your hips are in view.
2. Look at the coloured skeleton lines and joint dots on top of the camera image.
3. Raise one arm slowly overhead and lower it. Then turn your head from side to side.

**Expected (both font sizes):** the joint dots sit **on** your shoulders, elbows and wrists (not above, below or beside them); the lines follow your arm as it moves, with no lag or drift away from the body; nothing is cropped off at the top or bottom edge of the camera area (you can still see the dots for a hand raised near the top of the frame). Record how far off they look at font 2.0 (roughly in cm on your body): ______
**Known risk:** at font 2.0 (a wide, short camera area) the dots may sit too high or too low near the top and bottom of the frame. If so, that is the overlay mapping problem listed under B6.

### SES-3 System navigation bar (B2, B3a)
1. With **gesture** navigation, then **3-button** navigation, start a session.

**Expected:** the bottom of the panel (Pause and Finish) is not covered by the navigation bar or gesture handle, and nothing important is under the status bar at the top.

### SES-4 "No active session" screen (B2)
1. Start a session, then press the Home button (app in the background).
2. `adb shell am kill com.tech.stream`.
3. Reopen STREAM from the recents list.

**Expected:** either you land on the sign-in/Home flow normally, **or** (if the app restores the session screen) you see "No exercise in progress" with a **Go back** button that works. There must be no screen without a button. If you can't reach this state, write "not reachable".

### SES-5 TalkBack (B1)
1. Turn on TalkBack. In a session, swipe to the red strip and the call button.

**Expected:** the strip text is read in both languages; the button reads "Call 911 Tawagan ang 911" as a button; double-tap opens the dialer.

### SES-6 Elbow Extension counts with the hand closed, open and out of frame
1. Start an Elbow Extension session on a calibrated arm. Do 3 reps with the hand open, 3 with a closed fist, and 3 with the hand held out of the camera's view (arm still in frame).

**Expected:** Elbow Extension counts reps with the hand closed, open and out of frame; the arm still has to be in frame and the elbow close to the body (move the arm out of frame or swing the elbow away from your side and counting stops with "Move your arm into frame" / "Keep your elbow close to your side").

---

## Camera permission screens (B2)

### CAM-1 First visit
1. Fresh install (see Setup). Sign in, **Start Session**.

**Expected:** "Allow the camera to exercise", the explanation, an **Allow camera** button and **Go back**. Tapping Allow shows the system dialog; choosing Allow opens the live camera.

### CAM-2 Denied once
1. Reset the permission. At the system dialog choose **Don't allow**.

**Expected:** you stay on "Allow the camera to exercise" (still with both buttons). Allow camera shows the dialog again.

### CAM-3 Denied twice (blocked)
1. After CAM-2, tap **Allow camera** again and choose **Don't allow** (or "Don't ask again").

**Expected:** the screen changes to "The camera is turned off for STREAM" with four numbered steps, an **Open settings** button and **Go back**. Nothing else is needed to get out.

### CAM-4 Open settings and come back
1. From CAM-3 tap **Open settings**.
2. Follow the steps shown: find Permissions, tap Camera, choose the option that allows the camera while using the app.
3. Press Back until you are in STREAM.

**Expected:** STREAM's **app info page** opens. After allowing the camera and returning, STREAM shows the **live camera** (not the blocked screen) without restarting the app.

### CAM-5 Old refusal, fresh visit
1. Deny the camera twice in a previous run, close the app completely, reopen it, go to Start Session.
2. Tap **Allow camera**.

**Expected:** no system dialog appears (the phone won't show it), and the screen switches to the blocked "turned off" screen with **Open settings**.

### CAM-6 Wording on your phone brand (B2)
1. On your phone's brand (Samsung, Xiaomi, Oppo, Pixel...), follow steps 2 and 3 on the blocked screen literally.

**Expected:** you can complete them without guessing. Write the real menu names used on this phone: ______

---

## Exercise Detail (B2)

### DET-1 "We can't show this exercise right now"
1. Patient app: Home → **Start** on an exercise so its Detail screen is open.
2. Press the Home button (app in the background).
3. In the therapist portal, remove that exercise from this patient's plan.
4. Reopen STREAM (it refreshes on return).

**Expected:** the Detail screen is replaced by "We can't show this exercise right now" with **Try again** and **Go back**. **Try again** refreshes (it may stay on this screen because the exercise is gone, with no crash and no raw error text). **Go back** returns to the previous screen, whose list no longer has the exercise.

### DET-2 Loading state has a back button (B2) — optional
1. Turn on a slow connection, sign in fresh, open an exercise.

**Expected:** while it loads you see "Loading your exercise…" and a working **Go back**. If the load is too fast to see it, write "not reachable".

---

## Home (B1)

### HOME-1 Help and Messages entry cards
1. Sign in as a patient with a linked therapist. Scroll Home.
2. Tap **Message your therapist**. Go back. Tap **Help & emergency**. Go back.

**Expected:** two cards sit below the Start card. Message opens the conversation. Help opens the Help screen with the red emergency card first. Back returns to Home.

### HOME-2 Entry cards at large font
1. Set font 2.0 and look at the two cards.

**Expected:** titles and subtitles wrap without cutting words; the arrow on the right is still visible; each card is easy to tap.

---

## Help (B1)

### HELP-1 Emergency card first
1. Home → **Help & emergency**.

**Expected:** under the blue header the first thing is the red card: "Emergency? Call 911" (English then Filipino), the **Call 911** button, then the two paragraphs. The FAQs are below.

### HELP-2 Both languages on a Filipino phone
1. Switch the phone to Filipino and open Help.

**Expected:** the emergency card still shows **both** English and Filipino. (The rest of Help is still English for now.)

---

## Caregiver Mode (B1)

### CG-1 Emergency notice above the checklist
1. Home → **Caregiver mode**.

**Expected:** under the purple info box there is a compact red notice (pain/dizziness sentence in both languages) with **Call 911**. Tapping it opens the dialer with 911. At font 2.0 the text sits above a full-width button.

---

## Messages (B1)

### MSG-1 Notice and the keyboard
1. Open Messages with a linked therapist. Tap the message box so the keyboard opens.

**Expected:** a compact red notice ("Urgent or an emergency? Don't wait for a reply. Call 911." and the Filipino line) sits under the header. With the keyboard open the **message box and send button are fully visible above the keyboard**, and you can still read at least a couple of messages. Record how many message lines are visible at font 1.0 and 2.0: ______

### CONV-1 Therapist unreachable
1. Sign in as the patient **without** a linked therapist. Home → **Message your therapist**.

**Expected:** "No therapist linked yet", the redesigned red emergency card with a working **Call 911**, and **Open Help**.

---

## Colour and contrast (B3)
Do these on a real screen, indoors and (for COL-1) near a window or outdoors, because contrast problems show up most in bright light. The numbers are in `docs/ui-ux-audit-2026-10-11.md`; this checks that they look right on a phone.

### COL-1 Buttons and links in bright light
1. Raise the screen brightness to maximum. Open Login, Home, Exercises, Exercise Detail and Messages.

**Expected:** the main buttons (Sign In, Start, Open Details, Start Session, Send) are a **darker blue** than before, with white labels you can read without squinting; links ("Forgot your password?", "Register", "Start") are dark blue text, not light blue. If a label is hard to read, write which screen: ______

### COL-2 Bottom navigation (Home)
1. Look at the bar at the bottom of Home.

**Expected:** the bar is **white** (no blue or grey tint). The selected tab (Home) has a dark-blue icon and label with a light-blue pill; the other three are dark grey, easy to read, not pale grey.

### COL-3 Disabled Pause and Finish (session)
1. Start a session. Turn on airplane mode, tap **Finish**.

**Expected:** while "Saving session..." shows, Pause and Finish are a **flat blue-grey** with white labels. You can clearly see them against the dark panel and they clearly look switched off (not blue and green like the working buttons).

### COL-4 Text fields
1. Open Login and Register. Look at the empty fields, then tap one.

**Expected:** an unfocused field has a clearly visible grey-blue border; the focused one has a dark-blue border. Placeholder and label text is dark grey, not faint.

### COL-5 Progress chart and score chips
1. Open Progress (needs a few saved sessions).

**Expected:** the bars are solid and easy to tell from the white card (green, blue, orange, red darker than before) and match the legend dots. In the history list the chip text is dark on a light tint ("Excellent", "Good", "Fair", "Needs Work"), readable at a glance.

### COL-6 Greyscale check
1. Turn on greyscale (Settings → Accessibility → Colour and motion / Colour correction → Greyscale; the name varies by phone). Visit Home, Progress and a session.

**Expected:** every status is still understandable without colour: score chips have words, the emergency card has text and a phone icon, the session error box has a warning icon. Switch greyscale off afterwards.

### COL-7 Switches (Settings)
1. Open Settings and look at a switch that is **off**.

**Expected:** the off switch has a clearly visible grey-blue track with a white knob (not a faint pale track).

---

## Type and font (B4)

### TYP-1 DM Sans is on screen
1. Open Login, Home, Exercises and a session.

**Expected:** the text is DM Sans: round, geometric letters (the "a" and "g" are single-storey in headings, the numbers are even). Weights are visibly different: titles bold, labels medium, body regular. If every screen still looks like the phone's default font (Roboto), tell me which phone and Android version: ______

### TYP-2 Nothing is too small
1. Look at every main screen: Home, Exercises, Detail, Progress, Messages, Notifications, Profile, Settings, Help.

**Expected:** all the text you need to read (names, numbers, labels, the lines under titles, buttons) is comfortably readable at arm's length. Only timestamps and the chart's small numbers are smaller.

### TYP-3 Large text, screen by screen (font 1.3 and 2.0)
For each of Home, Exercises, Progress, Messages, Notifications, Settings, Help and Caregiver mode:
1. Set the font size (see Setup) and scroll the whole screen.

**Expected:** no word is cut in half ("Adhere / nce") and no button label is cut off. **Known breaks that are still there** (fixed with the shared components in B5, so just note whether you see them and whether there are others): the bottom bar labels ("Exercises", "Progress") at 1.3 and 2.0; "Adherence" in the Home stat cards at 1.3 and 2.0; the Home header ("3 day streak", "exercises") at 2.0; "Try Again" in the Progress legend at 2.0; notification text and score chips at 2.0; the raw date text in messages at 2.0. List any others: ______

### TYP-4 Filipino text
1. Switch the phone to Filipino and look at the screens that have Filipino text (Home entry cards, Help emergency card, camera permission, "can't show this exercise").

**Expected:** letters such as ñ and the longer Filipino words display correctly in DM Sans and wrap at word breaks, not in the middle of a word.

---

## Home, Exercises, Detail, Summary (B7)

### HOME-3 The next thing to do comes first
1. Open Home with at least one exercise assigned, at font size 1.0, 1.3 and 2.0.

**Expected:** straight under the blue header there is a card "Your next exercise" with the exercise name, its sets, reps and time, and one large Start button. It is visible without scrolling at 1.0 and 1.3, and also at 2.0 (the button ends about 615 dp down on a 800 dp screen). Below it: "Today's plan", then the three stat cards, then the Messages and Help cards, then Recent activity, then Caregiver mode. With no exercise assigned the first card says "Waiting for a plan" and has no Start button. Tapping Start opens the right exercise.

### HOME-4 Signing out asks first
1. On Home, tap the sign-out icon next to the bell.
2. Tap Cancel. Tap the icon again and tap outside the dialog. Then tap the icon and confirm.

**Expected:** a box "Sign out?" appears with "Are you sure you want to sign out of STREAM?". Cancel and tapping outside close it and you stay signed in. Only the red "Sign out" button signs you out. At 2.0 the two buttons are on two lines and fully readable. Profile's Sign Out uses the same box.

### HOME-5 Greeting follows the time of day
1. Open Home in the morning, afternoon and evening (or change the phone clock).

**Expected:** "Good morning," before noon, "Good afternoon," until 6 pm, "Good evening," after.

### HOME-6 Dates in Recent activity
1. Do a session today. Look at Recent activity on Home. Look at an older session.

**Expected:** "Today", "Yesterday", then a normal date in your phone's language and format (not 2026-10-10). Check once with the phone in Filipino.

### EX-1 Exercise cards
1. Open Exercises. Find an exercise with a demo video and one without.

**Expected:** no web address anywhere. An exercise with a video says "Demo video available" with an icon. The ROM line reads "How far to move: 30°–90°" (or "at least" / "up to"). "See details" is a big button. Chips say "Assigned" or "Done" with a check.

### DET-3 Start session and the safety line stay at the bottom
1. Open an exercise's Detail screen (one with lots of information, and one with little). Scroll the cards up and down, at 1.0 and 2.0.

**Expected:** a white bar stays fixed at the bottom while the page scrolls under it. In it, above the blue "Start session" button, a pale-red notice with a hospital icon says **"Stop if you feel pain or dizziness."**, in English and Filipino together up to 1.9 and in one language at 2.0. It is always there, even on an exercise with no instructions, and it looks like the app's notice (the same as the one on the session screen), not like a card of therapist instructions. There is no Call 911 button on this screen. The bar sits above the gesture bar or buttons; the button label is fully visible; at least half the screen is still page. **Wording is PENDING CLINICIAN REVIEW** (the same strings as the session screen).

### DET-4 Only real information
1. Open the Detail of an exercise that has little set up (no instructions, no joints, no video).

**Expected:** cards for missing things are simply not shown. There is no invented text such as "Follow the guided motion" or "No demo video provided". "How far to move" says "Your therapist has not set this." if no range was set. The Time card shows a dash and TalkBack says "Time: Self-paced".

### SUM-1 End-of-session summary
1. Finish a session (with another exercise still to do, and as the last one).

**Expected:** green header "Session complete"; Reps, Time, Goal reached; a card "How it went" with "How far you moved" and "Movement score" and one coaching sentence; **one** main blue button ("Next exercise", or "Back to home" when it is the last), then an outlined "Back to home", then a plain "Try again"; and the line "Your results are saved for your therapist." No "ROM", "Accuracy" or "Supabase" anywhere. At 2.0 every button is reachable by scrolling.

### GEN-5 Filipino phone, B7 screens
1. Switch the phone to Filipino and open Home, Exercises, Detail, Summary and the sign-out box.

**Expected:** all the words on these screens are Filipino (except names and anything the therapist typed). Tell me any line that sounds wrong or too formal: ______

---

## Progress, Notifications, Messages (B8)

### PRG-1 Score names and colours match everywhere
1. Open Progress, then Help, then Home (Recent activity).

**Expected:** the four band names are the same everywhere and nowhere do you see "Try Again" or "Keep Trying": **Excellent, Good, Fair, Needs Work** in the colour key, on every chip in the history, and in the Help answer "What do the scores mean?" (which also gives the numbers: 90%, 70%, 50%). Bar colours match the key (green, blue, orange, red). On a Filipino phone the four names are Filipino in all three places.

### PRG-2 The chart
1. On Progress, look at the bars with 1 session, 2 sessions and 7 or more. Then at font size 2.0.

**Expected:** every bar has its number above it and its position (1, 2, 3...) below it, **including the tallest bar** (the number under it used to be cut off); the caption "Sessions, oldest to newest" is under the bars. At 2.0 the numbers above the bars are left out (they are in the history list) and nothing is cut. With TalkBack, touching the chart reads one sentence: "Scores for your last 7 sessions, oldest to newest: 50%, 70%, ... Highest 100%, lowest 20%, latest 100%." and not seven separate bars.

### PRG-3 History rows
1. Look at the session history at 1.0 and 2.0.

**Expected:** each row has the exercise, "10 reps • 3 min 5 sec", the day ("Today", "Yesterday" or a normal date) and a chip with the band name; at 2.0 the chip is under the text.

### NOT-1 Notifications that cannot load
1. Turn on airplane mode. Open Notifications from Home.

**Expected:** a red message ("... check your connection" or similar) and a **Try again** button; it does **not** say "No notifications". Turn airplane mode off and tap Try again: the list appears and the red message is **gone** (it used to stay). With some notifications already on screen and a refresh failing, the message sits above the list and the list stays.

### NOT-2 Notification cards
1. Open Notifications with some read and some unread.

**Expected:** unread ones have a blue tint, a bold title and a dot; with TalkBack they say "Unread". The date is "Today", "Yesterday" or a normal date (never 2026-10-09). At 2.0 the date is under the title and no word is cut. "Mark all read" is at the top right of the header.

### MSG-2 Times and who wrote what
1. Open Messages with a few messages, some from today and an older one.

**Expected:** under each bubble a time like "Today, 8:15 AM" (your phone's 12 or 24 hour setting) or "Oct 10, 2026, 8:15 AM"; never "2026-10-10T08:15:22...". With TalkBack each bubble reads as one item: "Your therapist wrote: ... Sent Today, 8:15 AM" or "You wrote: ...". Check on a Filipino phone too.

### MSG-3 The keyboard (this replaces the guess in MSG-1)
1. Open Messages and tap the box so the keyboard opens, at font size 1.0 and 2.0, with gesture and 3-button navigation.

**Expected:** the box and the Send button sit **right above the keyboard**, nothing under it; with the keyboard closed the box clears the gesture bar. The red emergency notice stays under the header (it is not hidden); count how many message lines you can still read with the keyboard open at 1.0 and 2.0: ______ . If it is too few, tell me and I will make the notice collapse while you type.

### MSG-4 Messages that cannot load, and live updates
1. In airplane mode open Messages; then turn it off.

**Expected:** a red message with **Try again** (not a plain red line with a small "Retry"). If live updates pause, an orange message "Live updates are paused." with **Try again**. Sending a message that fails shows a red message above the box.

---

## Profile, Settings, Help, Caregiver, Exercises header (B9)

### SET-1 Settings shows only what works
1. Open Profile, then Settings.

**Expected:** a header ("Settings", "App information") and one card, **About**, with the app version. **No switches at all**: High Contrast, Large Text, Haptic Feedback, Voice Guidance, Exercise Reminders, Session Summaries, Therapist Messages and Weekly Reports are all hidden because nothing in the app or the portal reads them (the trace is in the audit doc). No "Platform" row, no "View Policy". The screen looks the same with the phone offline.

### SET-2 Version
1. Compare "App version" on Settings and Profile with the version on the phone (Settings, Apps, STREAM).

**Expected:** the same number (for example "1.0"), on both screens.

### PRO-1 Profile shows real things only
1. Open Profile. Then open it right after signing in on a slow connection, or in airplane mode with the data not yet loaded.

**Expected:** your name, email and account status as stored; if something is not known it is simply not shown (no "patient@stream.app", no "Active" made up), and the three stat cards show a dash instead of 0. The role chip says "Patient". At 2.0 the email goes under its label instead of being cut. A stat that is really 0 (a new patient) shows **0** / **0%**, not a dash. If the profile cannot be loaded (airplane mode, then open Profile) a red message appears under the header with a **Try again** button; turn the network back on, tap it, and the data fills in. While it is simply loading there is no message.

### PRO-2 Sign out
1. At the bottom of Profile, tap "Sign out" (a red outlined button), then Cancel, then again and confirm.

**Expected:** the same "Sign out?" box as on Home; Cancel keeps you signed in.

### HELP-3 Help without dead ends
1. Open Help (from Profile, and from Home).

**Expected:** the red emergency card first, then one blue button "Message your therapist" (it opens the chat), then "Questions and answers". There is no "Email Support", no "Tutorial Videos", nothing that says "Coming soon". Tap anywhere on a question: the answer opens and the arrow turns; tap again: it closes. With TalkBack each question says "Collapsed" or "Expanded". Read the answers: no "MediaPipe", "Supabase" or "ROM". The score answer says Excellent 90%, Good 70%, Fair 50%, Needs Work under 50%, like the chips on Progress. **The answer about pain is safety wording, PENDING CLINICIAN REVIEW.**

### CG-2 Caregiver checklist
1. Open Caregiver mode from Home. Look at the Start button. Tick the five items by tapping their words. Do it again at font size 2.0.

**Expected:** the button reads "Start supervised session" in a legible grey and does not respond, and above it a line says "Tick every item above to continue." Tapping the words of an item ticks it (you do not have to hit the checkbox). After the fifth item the line says "Everything is checked. You can start.", the button turns blue and opens the session. At 2.0 the title "Caregiver mode" is under the icon, nothing is cut, and you can scroll to the button. **The checklist wording (2 metres of space, a seat, no pain or dizziness) is safety wording, PENDING CLINICIAN REVIEW.**

### EX-2 Exercises header
1. Open Exercises from the bottom bar. Look at the very top of the screen, with the phone in gesture and in 3-button navigation, and with a phone that has a camera notch.

**Expected:** the blue band with the white back arrow and the title "Exercises" (as on the other screens) starts at the top of the screen with the clock and battery icons drawn on top of the blue, not over the white text; the title is below the status bar. Tell me if the title touches or sits under the status bar.

---

## Exercise session screen (B6)

Run these on a real phone with the front camera, in a room with a window or a bright wall behind you for SES-1, and once at font size 1.0, 1.3 and 2.0 (Settings > Display) for the layout items.

### SES-2d Does the skeleton sit on your body? (do this first)
The overlay is now placed with the same crop and mirror as the camera picture, using the size of the frame the phone really analysed (see the `session ... res=` line in the debug build's log). Before, it assumed 640 x 480 and could be off at the edges.
1. Start a counted exercise (for example shoulder flexion), stand about 1.5 m from the phone, whole upper body in view.
2. Raise your **left** arm. Watch the lines and joints on the screen.
3. Move your arm to the far left, far right, top and bottom of the picture, and stand closer so your shoulder is near the edge of the screen.
4. If you have a second phone with a different screen shape (taller, or nearly square), repeat on it.

**Expected:** the dots sit on your shoulder, elbow and wrist, within about a hand's width, in the middle **and** near the edges, and they do not drift apart from your body as you move outward. Your left arm is drawn on the same side of the screen as you see it (like a mirror). Write down the phone model(s) and the `res=` value: ______ If the dots are shifted in one direction, or the arm that moves is the opposite one, tell me which way and by roughly how much.

### SES-1 Text over the camera (bright room)
1. Sit with a bright window or a white wall behind you. Look at the timer (top right), the Back button (top left), the form pill and the exercise card at the bottom, and, if you can, the "Get into your starting position" prompt.

**Expected:** every word is white on a dark box and readable at a glance, not washed out by the picture behind. Tell me if any text is hard to read.

### SES-3 Good form or adjust, without relying on colour
1. During an exercise, move well (the pill says "Good form" with a tick) and then badly on purpose (it says "Adjust: ..." with a warning triangle, and the arm lines turn **dashed** orange with hollow dots).
2. Turn on a colour filter in the phone (Settings > Accessibility > Colour correction or Grayscale) and repeat.

**Expected:** you can tell good from adjust by the words, the icon and the line (solid / dashed) in every colour mode, including greyscale.

### SES-4 TalkBack and the rep counter
1. TalkBack on. Do three reps.
2. Let the coaching text change quickly (move in and out of position).

**Expected:** each rep is announced once as "N of M reps done", without interrupting what is being read. The coaching sentence is read when it really changes, **no more than once every few seconds**, and the same sentence is not repeated. Tell me if it is still too chatty or if you miss a hint.

### SES-5 Plain words, Filipino, and what is saved
1. English phone: read the exercise card, the status line and the calibration prompts. **Expected:** no "ROM", "Uncalibrated", "landmarks" or "MediaPipe"; it says "How far you moved" and "Movement score".
2. Filipino phone: do the same, including a rep ("Rep 3! ..."). **Expected:** the coaching and status lines are in Filipino; mark any that sound wrong: ______
3. Finish a session on the Filipino phone. In the portal (or Supabase, `session_logs.notes`), look at the new row. **Expected:** the note is the **English** sentence, exactly as on an English phone (this is deliberate; the stored value must not change with the phone's language).
4. Known and not changed: the spoken cues (text to speech) are always English.

### SES-6 Back and Finish ask first
1. During a session press the on-screen Back arrow, then the phone's own Back (button or gesture). **Expected:** "Leave this exercise?" with "Your reps and scores from this session will not be saved." Choose **Keep exercising**: you stay, the camera carries on. Choose **Leave**: you return to the previous screen. In Supabase the session row stays `in_progress` and no `session_logs` row is added (so the sentence is true).
2. Press **Finish** before the rep goal. **Expected:** "End now?" "You did X of Y reps." with the real numbers. **End session** saves as before; **Keep exercising** closes it.
3. Reach the goal, then press Finish. **Expected:** no question.
4. An exercise that is not counted: **Finish** ends without a question.

### SES-7 The exercise card at large text
1. Font 1.3, then 2.0. **Expected:** under the camera the card is one row, "About this exercise", with an arrow. Tap it: the name, arm, therapist note and figures open (and scroll if there is more than fits); tap again to close. Together with the form pill it never covers more than half of the camera picture.
2. During an exercise, move so the pill says "Adjust: ..." at each font size (1.0, 1.3, 2.0). **Expected:** the pill shows a short instruction, three words or so ("Adjust: elbow to your side"), complete, never ending in "...". The full sentence is in the opened card. On a Filipino phone the same. Tell me if a short wording is unclear or wrong: ______

### SES-8 Messages over the camera (banners)
1. Font 2.0. Turn on airplane mode and press **Finish** (a "Saving session..." box and an error appear over the camera).

**Expected:** if the text is longer than the space, the bottom edge of the boxes fades out; scroll the boxes to read the rest. With short text there is no fade.

### SES-0 Finish saves the session (do this before anything else in this section)
The step list, the Supabase API log lines to expect and the read-only confirmation query are in `docs/session-save-and-rep-count-investigation.md` ("Phone test for the save").
1. Debug build, test patient, start Elbow Extension, wait for the calibration, press **Finish**, then **End session**.

**Expected:** the summary screen opens (no red banner); in the API log `PATCH /rest/v1/sessions` 200 then `POST /rest/v1/session_logs` 201; in the database the row is `completed` with a log and the stored stats changed. Pause then Resume also work (a PATCH 200 each, no banner). Tell me the exact banner text and the API log lines if anything differs.

### SES-9 Panel at large text
1. Font 1.3 and 2.0, any exercise. **Expected:** "4 / 10 reps" (or the target, for an exercise that is not counted) is fully visible without scrolling the panel, Pause and Finish are not cut off, Call 911 is fully visible, and the camera is at least 40% of the screen height.

---

## Shared components (B5)

### HDR-1 Screen headers
1. Open Help, Settings, Progress, Notifications, Profile, Messages, an exercise's Detail screen, Caregiver mode and a finished session (Summary).

**Expected:** each header is one flat colour (blue; purple for Caregiver mode; green for Summary), no gradient, with white text you can read in bright light, including the lines under the titles. The round back button works on each. On Notifications, "Mark all read" is on the same row as the back button, to its right, and the title "Notifications" is on one line under them.

### HDR-2 Home header at each size
1. Open Home at font size 1.0, 1.3 and 2.0 (see Setup).

**Expected:** name and the bell and sign-out icons on the top row; the "3 day streak" chip under the name; then "Today's Progress" and the count. At 1.15 and above the icons move to the row of the streak chip. No word is cut, the streak chip text may go onto two lines at 2.0 ("3 day / streak").

### NAV-1 Bottom bar up to 1.3
1. At font size 1.0 and 1.3, look at the bar on Home. Tap each of the four tabs.

**Expected:** all four labels fully visible ("Exercises" and "Progress" a little wider than "Home"); the selected tab has the blue pill and blue label; the bar sits above the phone's gesture bar or buttons (white all the way to the bottom of the screen). With TalkBack: "Home, tab, selected" and "Exercises, tab, not selected" style announcements.

### NAV-2 Bottom bar in two rows (largest text)
1. At font size 2.0 (and, if your phone allows it, 1.5), look at the bar on Home. Tap each of the four tabs. Then go back to 1.3 and 1.0.

**Expected:** from about 1.4 up the bar is two rows of two (Home, Exercises on the first row; Progress, Profile on the second), every label full size and whole, about twice as tall as before. Each tab still works and shows the blue pill when selected. At 1.3 and below it is one row again. The switch happens when the labels stop fitting, so on a narrower phone it can happen at a slightly smaller size. Does the two-row bar feel too tall or hide too much of the screen? ______

### STATS-0 Patient statistics are hidden (until the patient_stats view exists)
1. Home: **no** "Sessions / Days in a row" row and **no** "N day streak" under the greeting. Profile: no stat cards. As a therapist (Android): the patient screen shows only "Assigned", no "Performance Overview", no "Adherence" or "Avg" numbers; the patient list shows no "% adherence".
2. Nowhere does the app say "Plan followed" or "Adherence".

**Expected:** nothing in the app shows a number that comes from the stale `patients` columns. If you see a "0%", a "0 day streak" or any percentage that is not today's plan progress ("0 of 2 done"), tell me where.

### STAT-1 Stat cards
1. Check Home (Adherence, Sessions, Day Streak), Progress (Sessions, Avg Score, Total Reps), Profile (Sessions, Adherence, Avg Accuracy), an exercise Detail screen (Sets, Reps, Time) and a finished-session summary (Reps, Time, Score). At font size 1.0, 1.3 and 2.0.

**Expected:** at 1.0 three cards side by side, each with its icon, number and label. At 1.3 and 2.0 (or whenever a label no longer fits) three full-width cards, one under the other, with the label above the number. No label is cut. With TalkBack, each card is one item: "Adherence: 80%".

### BTN-1 Buttons
1. Look at Start (Home), Open Details (Exercises), Start Session (Detail), Sign Out dialog (Profile) and the "Go back" / "Try again" buttons on the dead-end screens.

**Expected:** each button is at least about 1 cm tall, easy to hit with a thumb; label fully visible, wraps onto a second line if long; the Sign Out confirmation button is red, Cancel is outlined.

### CHIP-1 Status chips and legend
1. On Progress, look at the score chips next to each session and the colour key ("Excellent", "Good", "Fair", "Needs Work"). At 2.0.

**Expected:** every chip reads clearly on its tint; at 2.0 the chip drops under the exercise name instead of squeezing it; the colour key wraps onto two lines and each entry (dot and words) stays together. (Known: a chip may say "Needs Work" while the key says "Try Again"; fixed with the copy in B8.)

### MSGBOX-1 Error messages are announced
1. Turn on TalkBack. Turn on airplane mode and pull to refresh Home (or open Exercises).

**Expected:** when the red message appears, TalkBack reads it without you touching it.

### SHAPE-1 Corners
1. Compare cards, buttons and the Sign Out dialog.

**Expected:** card corners look the same on every screen (large cards 20, normal cards 16, small cards and fields 12); the Sign Out dialog has the same rounded corners.

---

## Icons (Lucide set, `ui/icons/StreamIcons.kt`)

### ICO-1 Every icon-only button has a name (TalkBack)
1. TalkBack on. On Home touch the bell and the sign-out icon; on Messages the send button; on an exercise camera screen the back arrow and pause/stop; on the therapist screens the back arrow and sign-out; on Login and Register the show/hide password icon.

**Expected:** each is announced with what it does ("Notifications", "Sign out", "Send", "Back", ...), never just "button" or "unlabelled". Icons that sit beside a visible label are skipped by TalkBack (the label is read once).

### ICO-2 Icons at large text
1. Settings > Display > Font size at 1.3 and then the largest.
2. Visit Home, Exercises, the exercise detail, Progress, Profile, Help, Caregiver mode and the therapist Dashboard and a patient's detail.

**Expected:** every icon is crisp, the same size as before, not cut off, and sits level with its text. Touch targets are still 48dp (the bell, sign-out, back and send buttons).

### ICO-3 Nothing looks like the old Material icons, and nothing is missing
1. Walk through every screen listed above, plus the sign-in, registration (patient and therapist), role selection, forgot-password, email-verification and onboarding screens.

**Expected:** all icons are thin outline icons with rounded ends; none is blank, doubled or an empty square. Directional icons (back, forward, sign out, send) point the right way. The patient bottom bar and the therapist bottom bar both show icon + label. Mark any screen where an icon is missing or looks wrong: ______

### ICO-4 Therapist, sign-in and onboarding screens (no automatic screenshot covers these)
1. Therapist: Dashboard, Patients, Alerts, Profile tabs; open a patient (Sessions, Progress, Notes tabs); the Add button; sign out.
2. Sign-in: Login, Register as patient, Register as therapist, Forgot password, Email verification, Role selector, Onboarding pages.

**Expected:** layout identical to before, only the icon drawings differ.

## Sign-in screens and splash (B10)

### AUTH-1 TalkBack reads the password buttons (B10, F-11)
1. TalkBack on. Open **Login**, focus the eye icon at the end of the Password field. Then open **Register** (choose a role) and focus the eye icon on Password and on Confirm password.
2. Double-tap one of them, then focus it again.

**Expected:** it says **"Show password, button"** while the text is hidden and **"Hide password, button"** once shown (Filipino phone: "Ipakita ang password" / "Itago ang password"). Each of the three buttons flips only its own field. Typing and the other field are unaffected.

### AUTH-2 Keyboard Next / Done on all three forms (B10, F-37)
1. **Login:** tap Email. The action key says Next; tap it, the cursor goes to Password. The key now says Done. With a password typed, tap Done: it signs in. Clear the email and tap Done again: nothing happens (the Sign In button is grey as well).
2. **Register** (patient, then therapist): go through Full name, Email, Password, Confirm password and the profile fields with Next only. Email should show the @ keyboard, Age the number pad, Full name capital letters per word. On the last field (patient: Invite code, therapist: License) tap Done with the form complete: registration starts. With a password under 8 characters or two different passwords, Done does nothing.
3. **Forgot password:** Email shows the @ keyboard, the key says Done. Done with an empty or badly typed address shows the same message the button shows; with a good address it sends the link.

**Expected:** as written; nothing submits that the button would refuse. Note anything that moved the wrong way: ______

### SPL-1 Cold start shows the logo loader, no flash (B10, F-41; loader added later)
1. Force-stop the app (Settings, Apps, STREAM, Force stop), then open it from the launcher. Do it signed in and signed out, and once with the phone in dark mode.
2. Watch from the first frame until Home or Login appears.

**Expected:** a pale grey-white screen straight away (no white flash, no purple), then the STREAM logo, dim and breathing, in the middle (about 62% of the short side, never stretched). The neural nodes light up one after another along the network lines, a bright signal travels along each connection, energy crosses to the heartbeat (blue to cyan to teal), the heartbeat draws left to right and the brain lights, and a strong final heartbeat with a brief glow plays once before Home or Login appears. There is no spinner and no progress bar. Signed out it is quick (the restore is instant); signed in it follows the network. On Android 12 and later the system splash (launcher icon) comes first on the same pale colour. With TalkBack on, "Loading…" is read once. Note any white, black or oddly coloured frame, any stutter, and how long the whole thing took signed out and signed in: ______

### SPL-2 Loader error state (loader added with the web port)
1. Turn on airplane mode, force-stop the app, and open it while signed in.
2. Watch the splash.

**Expected:** if restoring the sign-in fails outright, the logo shows the restrained error look (the signal slows, one connection flickers, a thin amber ring on the last active node, the heartbeat dims) for about 1.6 seconds and the app then carries on to Login. The logo is never fully red. If it does not fail (restoring offline can succeed from the saved session) write "not reachable": ______

### SPL-3 Loader with animations turned off (reduced motion)
1. Settings, Accessibility, turn on **Remove animations** (or set animator duration scale to off in Developer options). Force-stop and open the app.

**Expected:** no travelling dots, no node pop or scale, no logo scale-up at the end: the lines and nodes fade in, the heartbeat still reveals, and the completion is a brightness and glow fade only. It still hands over to Home or Login exactly once. Turn animations back on afterwards. Note anything that still moves a lot: ______

### SPL-4 Loader smoothness and sizes (loader added with the web port)
1. On the oldest or slowest phone you have, open the app cold three times. Also try a small phone and a tablet, and rotate if the device allows (the app is portrait only).

**Expected:** the animation stays smooth (no visible stutter during the signal travel or the final glow), the logo stays centered and fully visible (nothing cut off, including during the glow), and it looks the same as the web loader at `/loader-preview.html`. Note the device and any dropped frames: ______

## Greeting, empty states and Try again (B11)

### HOM-1 Greeting follows the clock (B11, F-40; sharpens HOME-5)
1. Open Home at different times (or change the phone's time, Settings, Date and time, turn off automatic time, and set 04:59, 05:00, 11:59, 12:00, 17:59, 18:00 and 00:00). Pull down to refresh or reopen the app between changes.
2. On a Filipino phone repeat once.

**Expected:** 05:00 to 11:59 "Good morning," / "Magandang umaga,"; 12:00 to 17:59 "Good afternoon," / "Magandang hapon,"; every other time, **including midnight and the small hours (00:00 to 04:59)**, "Good evening," / "Magandang gabi,". Turn automatic time back on afterwards.

### EMP-1 The three empty states on a brand-new patient account (B11, F-42)
1. Sign in as a **new patient with no assigned plan and no sessions** (and a linked therapist). Open **Exercises**, **Progress** and the **bell** on Home. Do it again with font 2.0 and with a Filipino phone.
2. Tap each button.

**Expected:**
- **Exercises:** "Your therapist hasn't assigned any exercises yet." with a **Message your therapist** button that opens the chat. No "Try again".
- **Progress:** "Complete your first session to see your progress." with a **Go to your exercises** button that opens Exercises. No "Try again". The three stat cards say 0 (that is true), the history card holds the message.
- **Notifications:** "You're all caught up." and **no button**.
- At 2.0 the sentence wraps on whole words and the button is fully visible without scrolling.
- None of the three shows a red message, and none says "Loading…" once it has loaded.

### ERR-1 Try again in airplane mode on Home, Exercises and Progress (B11, F-43)
1. Sign in while online, force-stop the app, turn on **airplane mode**, and reopen it (the saved sign-in is restored, then the loads fail). On Home pull down to refresh. Open **Exercises** and **Progress** and pull down on each.
2. Note the message, then tap **Try again** while still offline, then turn airplane mode off and tap **Try again** again.

**Expected:** each screen shows a plain red message (no technical text, no "Exception") and a **Try again** button under it (Home: under the message above the plan; Exercises and Progress: under the message, full width when there is no data). Offline, Try again shows the message again. Online, the message disappears and the data appears **without leaving the screen** (Progress included: it must not keep the old message). On Exercises and Progress a failed load is **never** shown as "Your therapist hasn't assigned..." or "Complete your first session...". While it loads, Home's button is greyed; Exercises and Progress show "Loading…". Note anything different: ______

## Whole app

### GEN-1 Phone without a dialer (B1)
1. On a tablet or device without phone support, open Help and tap **Call 911**.

**Expected:** a short message (English and Filipino): "Couldn't open the phone app. Dial 911 on your phone." No crash.

### GEN-2 TalkBack on the emergency card (B1)
1. TalkBack on, Help screen.

**Expected:** the title is announced as a heading, then the button, then the paragraphs, in a sensible order.

### GEN-3 Filipino phone, new text (B1, B2)
1. Phone in Filipino. Visit Home entries, the camera permission screens, the detail "can't show" screen.

**Expected:** all new text appears in Filipino and nothing is cut off at font 1.3 or 2.0. Mark any wording that sounds wrong to a native speaker: ______

### GEN-4 Release build smoke test (R8, commit fb5e0fc)
1. Install a **signed release** build. Sign in, run a full exercise session with pose tracking, tap **Finish**.
2. Open Progress.

**Expected:** login works; the camera shows the skeleton overlay and reps count; the session saves ("Session complete"); it appears in Progress. R8 problems with MediaPipe or serialization show up only at runtime, so this must be run before any release.

## D-011 Heavy: one paired phone test after all revisions

Use the same phone for both runs. Put platform-tools on `PATH` and target `adb -s 30af3187`. Keep exercise, arm, ROM target, camera framing, lighting and movement pace the same. Capture `adb -s 30af3187 logcat -v time -s STREAM_CAL:D` for each run. Do not merge the logs.

1. **Run 1, Lite baseline:** install `C:\Users\Ethan\stream\test-builds\stream-lite-baseline-c177186.apk`. Start a fresh session, complete 10 manually counted Elbow Flexion reps, then a fast set. Record the displayed count against the manual count and any duplicate or missed rep.
2. **Run 2, Heavy:** install the D-011 Heavy debug APK and repeat the same 10 reps and fast set. Note a model-load crash, tracking interruption, or difference in displayed count.
3. Compare elapsed-time pose FPS (callbacks and callbacks with landmarks), submit-to-result pose latency, frame-to-UI-state rep latency, GPU active delegate versus CPU fallback and its logged `fallback_reason`, and manual versus displayed counts. Check leave/re-enter and pause/resume. Record phone thermal state and resolution with each run.
4. If Heavy is too slow, record the numbers and report them before any move to `full`. Nathan decides whether to change the model decision. Do not adjust calibration thresholds from this test without a separate review.

## Accuracy validation and paced Elbow Flexion — final paired phone run

Run this within the single D-011 Lite/Heavy phone window above, **after Claude applies and live-verifies** the nullable `session_logs.validation_status` and `validation_reason` migration. Use `adb -s 30af3187`, the same assigned arm, a positive therapist ROM target, camera position, lighting and calibration approach. Use a healthy demonstrator if a fast pace is unsafe for a patient. Keep separate `STREAM_CAL` logs for each APK and pace.

1. On the archived Lite baseline, do separate manually counted **10-rep sessions** at slow (4 s/cycle), normal (2 s/cycle), and a comfortable fast pace (target 1 s/cycle, if safe). Rest between sessions. Record displayed versus manual reps, visible form issues, saved numeric score/ROM, and the telemetry. This older APK does not write validation fields; expect null, not `supported`.
2. Install the Heavy candidate and repeat the three 10-rep sessions. For each completed session, check `session_logs.validation_status` and `validation_reason`: `supported/ok` only when calibrated, ROM target present and counted peak rules passed; otherwise record the actual stable reason. The label is the app's rule-check support for reading its ROM score, not clinical accuracy. Check that the saved numeric score and ROM remain as measured.
3. Compare elapsed-time pose FPS, callbacks with landmarks, pose latency, `frame_to_ui_state_ms`, active GPU/CPU delegate and fallback reason, model-load failures, and missed or duplicate reps. Fast movement may skip a peak or reset under Heavy's callback cadence; record the numbers before proposing any guard, threshold or model change.
4. Include one zero-rep or missing-ROM-target session and, if reachable, an uncalibrated fallback or weak-form rep. Confirm the reason priority and that a failed log save does not show a successful session. Record the session IDs and observations for Chapter 4; label phone observations only after the run.

## Consented sampled skeleton replay — final Heavy phone run

Run after Claude creates and live-verifies `session_replays` and its retention/RLS policy. This is sampled movement, not video. Use the same `adb -s 30af3187` phone in the final Heavy test; do not add a separate phone round.

1. **Consented:** Before moving, turn on **Record this set for your therapist**. Complete a set of up to 60 seconds and finish the session. Confirm the session results save and one replay row exists with `skeleton-replay-v1`, Heavy model name, at most 300 frames and 64 KiB, increasing relative times starting at 0. Under the assigned, verified active therapist login, open the portal replay and compare its sampled movement and timing with what you did. It must say “sampled movement, not video.”
2. **Declined:** In another session, leave the control off and finish normally. Confirm the session results save and no `session_replays` row exists for that session. Also try turning it on, then off before Finish: earlier samples must be discarded and no row saved.
3. **Low visibility and pause:** With consent on, briefly hide one wrist, then restore it. The portal should show a gap or missing joint, not a fabricated continuous limb. Pause for several seconds and resume; no samples should be captured during the pause. Compare actual sample cadence with Heavy's `STREAM_CAL` pose callback cadence; do not assume 5 frames/s.
4. **Upload failure:** If practical, interrupt the replay insert after the ordinary session and log save. The app must say **Replay not saved** while still letting you continue to the saved session results. Confirm no replay badge or playback is claimed on the portal. Record any crash, timeout or unexpected data access.
5. Repeat the consent control and failure message at large font and in Filipino. Check TalkBack names the switch and Continue button. Filipino strings need Nathan's native-speaker review before release.
