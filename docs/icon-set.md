# Icon set (Android)

One icon set for the whole app, patient and therapist screens: **Lucide**, outline, 2px stroke, 24 grid. It is the same set the therapist portal uses (portal repo `docs/icon-set.md` is the master mapping; this file is the Android side of it). No emoji as icons, no `Icons.Default.*` / `Icons.Filled.*` / `Icons.AutoMirrored.*`.

`StreamIcons` (`ui/icons/StreamIcons.kt`) is **generated** (`tools/gen-stream-icons.mjs`, see `docs/third-party.md`). Each entry is an `ImageVector`, so it drops into every place that took a Material icon:

```kotlin
Icon(StreamIcons.Send, contentDescription = stringResource(R.string.send))      // icon-only control
Icon(StreamIcons.PersonAdd, contentDescription = null, modifier = Modifier.size(IconSize.Medium))  // beside a label
```

## Rules

| Rule | Value |
|---|---|
| Sizes | `IconSize.Small` 16dp (table cells, inline with small text), `IconSize.Medium` 20dp (navigation and buttons that also have a text label), `IconSize.Large` 24dp (icon-only controls) |
| Colour | Inherit the content colour (`LocalContentColor`); pass `tint` only for status (success, warning, error, info), and never as the only signal |
| Decorative icon | Next to a visible label: `contentDescription = null` |
| Icon-only control | `contentDescription` names the action (a string resource, so it is translated) |
| Touch target | 48dp (the repo's rule; the portal's minimum is 44) |
| RTL | Directional icons (`Send`, `LogOut`, `ArrowBack`, `ArrowForward`, `ChevronRight`) mirror automatically |

## Mapping: what each Material icon became

| Material icon (was) | `StreamIcons.` | Lucide |
|---|---|---|
| Dashboard | `Dashboard` | `layout-dashboard` |
| Home | `Home` | `house` |
| People, SupervisedUserCircle | `Patients` | `users` |
| Person | `Person` | `user` |
| PersonAdd | `PersonAdd` | `user-plus` |
| Add | `Add` | `plus` |
| FitnessCenter | `Exercise` | `dumbbell` |
| AssignmentTurnedIn, Assignment | `AssignPlan` | `clipboard-check` |
| MonitorHeart | `Activity` | `activity` |
| PlayArrow | `Play` | `play` |
| Pause, Stop, Repeat, Refresh | `Pause`, `Stop`, `Repeat`, `Refresh` | `pause`, `square`, `repeat`, `refresh-cw` |
| Notifications | `Notifications` | `bell` |
| NotificationImportant | `NotificationImportant` | `bell-ring` |
| Message | `Message` | `message-square` |
| Email, MarkEmailRead | `Email`, `EmailRead` | `mail`, `mail-check` |
| Send | `Send` | `send` |
| Settings | `Settings` | `settings` |
| Logout, ExitToApp | `LogOut` | `log-out` |
| ArrowBack, ArrowForward | `ArrowBack`, `ArrowForward` | `arrow-left`, `arrow-right` |
| NavigateNext, ChevronRight | `ChevronRight` | `chevron-right` |
| Check | `Check` | `check` |
| CheckCircle | `CheckCircle` | `circle-check` |
| Warning | `Warning` | `triangle-alert` |
| Info | `Info` | `info` |
| Help | `Help` | `circle-question-mark` (alias `circle-help`) |
| Visibility, VisibilityOff | `Visibility`, `VisibilityOff` | `eye`, `eye-off` |
| Lock, VpnKey | `Lock`, `Key` | `lock`, `key-round` |
| ExpandMore, ArrowDropDown | `ExpandMore` | `chevron-down` |
| ExpandLess | `ExpandLess` | `chevron-up` |
| BarChart | `ProgressChart` | `chart-column` |
| TrendingUp, TrendingDown | `TrendingUp`, `TrendingDown` | `trending-up`, `trending-down` |
| CalendarToday, EventBusy | `Calendar`, `CalendarOff` | `calendar`, `calendar-x` |
| AccessTime, Alarm, Timer | `Clock`, `Alarm`, `Timer` | `clock`, `alarm-clock`, `timer` |
| Shield | `Shield` | `shield` |
| CameraAlt, SmartDisplay | `Camera`, `VideoPlay` | `camera`, `circle-play` |
| LocalHospital, MedicalServices | `Hospital`, `Clinician` | `hospital`, `stethoscope` |
| MedicalInformation | `MedicalInfo` | `file-heart` |
| Accessibility | `Accessibility` | `accessibility` |
| Chair | `Seating` | `armchair` |
| Cake | `Birthday` | `cake` |
| Badge | `IdCard` | `id-card` |
| Favorite | `Favorite` | `heart` |
| Whatshot | `Streak` | `flame` |
| EmojiEvents | `Achievement` | `trophy` |
| TipsAndUpdates | `Tip` | `lightbulb` |
| TrackChanges | `Goal` | `target` |
| Psychology | `Brain` | `brain` |
| Call | `Phone` | `phone` |
| NoteAdd | `AddNote` | `file-plus` |
| Circle | `Dot` | `circle` |
| SpaceBar | `SpaceBar` | `space` |

Not used on a screen yet but available for the portal's shared set: `Report` (`file-text`), `Search`, `Close` (`x`), `Error` (`circle-alert`), `Admin` (`shield-check`).
