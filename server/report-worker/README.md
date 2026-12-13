# Report worker

A small Cloudflare Worker behind the app's **Send report** button. It accepts `POST /v1/report`, keeps only the fields
the app sends (version, device model, Android SDK, preset, comment, report text), stores the report in Workers KV for
90 days and answers with a code such as `GM-4F2K7Q`. It does not store IP addresses; the address is only used to limit
one sender to 5 reports a minute.

The app sends nothing on its own. A report leaves the phone only after the user taps Send, and the app cleans it with
the same filter as the command log first (`app/src/main/java/com/ghostmode/app/support/BugReport.kt`).

## Deploy

```sh
npx wrangler login
npx wrangler deploy
```

`wrangler.toml` holds the KV namespace id. For a new account, create one with
`npx wrangler kv namespace create ghostmode-reports` and put its id there.

## Read reports

```sh
# newest last: keys are "<received time>_<code>"
npx wrangler kv key list --binding REPORTS --remote
# one report as JSON
npx wrangler kv key get "<key>" --binding REPORTS --remote
```

The Cloudflare dashboard shows the same under Storage & databases → Workers KV → ghostmode-reports.
