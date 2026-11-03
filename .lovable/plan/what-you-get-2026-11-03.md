- T-Minus — SpaceX-style countdown clock

## What you get

A single full-screen page showing only the clock, styled like the SpaceX launch webcast timer: thin, wide, monospaced white digits on a black background, no boxes or borders.

- Display: `T-00:03:00.00` (hh:mm:ss + hundredths)
- Tap/click the clock to start; tap again to pause
- When it reaches zero it flips to `T+` and counts up
- Edit time: tap a small "Edit" control (or double-tap the clock) to type hours, minutes, seconds; reset button returns to the set time
- Floating feel: clock centered, auto-scales to fit phone or desktop; a "Pop out" button opens it as a small always-on-top Picture-in-Picture window (supported in Chrome/Edge desktop) so it floats over other apps
- Controls fade out when idle so only the clock shows
- Last set time remembered on the device

## Technical details

- Rewrite `src/routes/index.tsx`; components in `src/components/clock/`
- Timer uses `performance.now()` + `requestAnimationFrame` for accuracy; pure `formatTime(ms)` helper with a unit test (T- / T+ sign, zero crossover)
- Font: "Saira" / "Orbitron"-style wide sans via Google Fonts link in `__root.tsx`; tabular digits to prevent jitter
- Document Picture-in-Picture API for pop-out, hidden when unsupported
- Dark tokens in `styles.css`; head() metadata for T-Minus
- The font family is from this website [https://www.dafont.com/forum/read/458868/countdown-font]