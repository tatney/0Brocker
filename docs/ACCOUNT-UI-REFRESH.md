# Account UI refresh - 15 December 2026

Installed live build 34 (`1.0.0-live.20261215.34`) on Samsung SM-A805F, preserving its session and private profile photo.

- Profile editing shares the signup date selector, offers only Male/Female gender choices and includes an editable username with format validation.
- Deployed `20261215002000_profile_username.sql`: authenticated users can claim/change only their own unique case-insensitive username; personal-detail writes retain the claimed handle. Save-profile gender validation is also Male/Female. Existing stored profiles were not rewritten.
- Menu identity/photo and Settings control open Settings. Profile is an explicit item inside Settings. The duplicate Profile menu shortcut and Settings-inside-Profile row were removed.
- Menu loads the saved username, falling back to full name only for older accounts without one. The requested username was normalized to `tatney`, saved with user authorization and observed in the phone menu.
- Settings uses a plum identity header, lavender background, cream sections and filled account rows. Login/signup use a coordinated lavender canvas, cream forms and plum/gold branding. Dark-theme branches remain supported; the visual acceptance in this release covers the phone's Light preference.

Validation: shared JVM suite and Android compilation/build passed; isolated username tests passed editing and duplicate/case-collision rejection; hosted rollback rehearsal passed owner username changes before deployment. On-phone checks passed Settings-to-Profile navigation, date-dialog open/cancel, username field, exactly two gender radios, menu username, and existing photo retention. Login/signup and Settings screenshots were reviewed. No real birth date, gender, password or photo was changed during visual checks. Landscape/tablet, TalkBack and larger text modes were not re-tested in this release.

Private visual artifacts and contract: `.scratch/account-ui-34/evidence.json` and its local PNGs. The frontend-design-direction evidence checker passed after screenshot review. These screenshots contain personal account information and are excluded from Git.
