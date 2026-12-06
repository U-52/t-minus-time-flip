<!-- LOVABLE:BEGIN -->
> [!IMPORTANT]
> This project is connected to [Lovable](https://lovable.dev). Avoid rewriting
> published git history — force pushing, or rebasing/amending/squashing commits
> that are already pushed — as it rewrites history on Lovable's side and the
> user will likely lose their project history.
>
> Commits you push to the connected branch sync back to Lovable and show up in
> the editor, so keep the branch in a working state.
<!-- LOVABLE:END -->

- Keep timer state in the home Clock component and render into separate floating windows via a portal; this preserves controls and the entered duration without navigating away.
- Maintain the standalone Android Kotlin source in native/T-Minus and build downloadable APKs from a temporary copy; this keeps native updates reproducible without adding build output to the web project.
- Keep the native keypad in a height-weighted layout with a fixed action footer; Float remains reachable without scrolling on compact screens.
- Use a local, cancellable launch animation without waiting on network work; startup stays brief and does not affect the floating timer service.
- Keep generated Android launcher mipmaps in native resources and the uploaded original as an asset pointer; Android resource compilation requires local images and offline builds must remain reproducible.
- Render the native chip using natural-width character cells around a stable center anchor; variable digit widths must not move its center.
- Route game-save reads through WorldFileReader with direct legacy storage and an authorized Shizuku user service only; keep all reads off the main thread and expose access failures.
- Keep game world-time estimation separate from TimerState; normal mode remains monotonic and game mode never writes to game files.
