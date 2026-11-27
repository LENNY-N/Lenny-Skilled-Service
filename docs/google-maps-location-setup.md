# Free Google Maps location flow

No Google Cloud project, API key, billing account, or embedded map is needed.

## Customer

Enter a private address or landmark manually, or tap **Open Google Maps**. Select the service location in Google Maps and choose **Share > Copy link**. Return to Lenny and paste it into **Google Maps location link**. Address and link may both be supplied. Lenny does not receive the selected pin automatically and does not read the clipboard automatically.

The shared Compose form validates supported HTTPS Google Maps links. Invalid links prevent continuing until corrected or cleared. Manual entry remains available without a maps app. If Google Maps is not installed, the operating system can open the link in a browser.

## Provider

Only bookings with a booking ID display the private contact card, following the existing UI visibility rule. A shared location opens unchanged in Google Maps/browser; the provider then chooses Directions there. Lenny does not expand short links or guess coordinates. Manual addresses and older coordinate pins retain the direct Directions action.

The existing optional `customerPhone` booking response field opens the system dialer. Missing or invalid numbers display an unavailable message.

## Data and platforms

The request sends the address as `exactLocation` (optional, up to 1000 characters) and the validated link separately as `locationUrl` (optional, up to 2048 characters), matching the current backend contract. At least one is required. Both postings and direct invitations use these fields. Customer requests and customer/provider bookings read `locationUrl` from GET responses and accept nullable addresses. Older drafts with a link inside the address are split into the dedicated fields when submitted. No backend schema change or new local settings key is required. Short links from `maps.app.goo.gl` and `goo.gl/maps`, as well as supported full Google Maps links, are accepted. Other domains, non-HTTPS links, credentials in URLs, and nonstandard ports are rejected.

Shared form/state and provider UI live in commonMain. Android and iOS use expect/actual adapters solely to open external Maps/browser and dialer actions. The previous WebView picker, JavaScript API configuration, and key metadata have been removed.

Android and iOS are configured to use `https://lenny.tera.et/`, whose published API includes the dedicated location fields. Live authenticated booking verification still requires an authorized provider session; a prior request from the connected session returned HTTP 403.

## Device verification

- Test manual-only, link-only, and address-plus-link requests through posting and direct invitation.
- Open Google Maps, copy a shared pin link, return to Lenny, paste, and submit.
- Check invalid links, link removal, returning to edit a saved draft, and unavailable external apps.
- Confirm pending requests hide private details and booked providers can open shared locations.
- Verify manual address and older coordinate-pin Directions actions.
- Test the real dialer with a supplied customerPhone on Android and iOS.
- iOS compilation and device checks require macOS/Xcode.

Google documents free Maps URLs at https://developers.google.com/maps/architecture/maps-url.
