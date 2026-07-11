# TV Remote Pointer Mode

## Goal

Let a TV remote operate webpage controls that do not accept directional focus, without changing webpage content or automatically dismissing anything.

## User Interaction

1. While viewing a webpage, hold the remote Confirm/OK key for about one second.
2. A visible cursor appears in the center of the screen with a brief control hint.
3. Direction keys move the cursor in fixed increments, clamped inside the webpage bounds.
4. A short Confirm/OK press sends one normal touch tap at the cursor position.
5. Back hides the cursor. Once hidden, Back keeps the existing browser behavior.

## Scope

- This is generic WebView input support. It does not inspect, modify, filter, or special-case any website.
- Normal webpage navigation and scrolling remain unchanged while pointer mode is off.
- Pointer mode is only active after a deliberate long Confirm/OK press.

## Components

- `RemotePointerState`: pure state object for cursor visibility, position, movement bounds, and key hold timing.
- `RemotePointerOverlay`: draws the cursor and short hint above the WebView.
- `MainActivity`: routes remote keys to the pointer while it is active and dispatches a standard touch down/up pair to the WebView for each cursor click.

## Error Handling

- If a webpage does not react to a tap, no second tap is generated automatically.
- If a touch dispatch fails, pointer mode stays open so the user can adjust the cursor and try again.
- The cursor always remains within the visible WebView area.

## Verification

- Unit tests cover pointer activation, movement, bounds, and Back behavior.
- Build and existing unit tests pass.
- APK signing and alignment verification pass.
- On a connected Android device, a webpage button can be reached by entering pointer mode, moving the cursor, and pressing Confirm/OK.

## Out of Scope

- Website-specific scripts or selectors.
- Automatic popup dismissal, advertising suppression, source extraction, or webpage scraping.
- Phone pairing or a network remote-control service.
