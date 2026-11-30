# COMMAND HISTORY — ANDROID (Phase 7)

**Status: implemented, not runtime verified** (no Android SDK on the build machine — see the Phase 7 report).

## Screen

- Route: `TarmsRoute.CommandHistory`
- Composable: `CommandHistoryScreen` (stateful) + `CommandHistoryContent` (stateless, test-driven)
- ViewModel: `CommandHistoryViewModel` (Hilt, `@HiltViewModel`)
- Entry point: Settings → Governance & Identity → **Command History**

## Data flow

```
CommandHistoryContent
  ← CommandHistoryUiState
  ← CommandHistoryViewModel
      ← AdvancedManagementRepository.fetchCommandHistory(CommandHistoryQuery)
          ← TarmsBackendApi.getCommands("$base/v1/commands?…")
              ← GET /v1/commands  (server enforces owner scope)
```

Query parameters sent: `commandType`, `status`, `deviceId` (when supplied), `fromEpochMs`, `toEpochMs`, `limit`, `offset`.
Response fields used: `commands[]`, `total`, `returned`, `limit`, `offset`, `hasMore`.

No client-supplied owner or device identity is trusted: `/v1/commands` resolves the operator from the bearer token and filters by `getOwnedDevices()` **before** applying any query filter.

## Behaviour

| Requirement | Implementation |
|---|---|
| Owner-scoped list | Server-side only; the client never sends an owner id |
| Type filter | `FilterChip` per allowlisted command type, forwarded as `commandType` |
| Status filter | `FilterChip` per backend state (`PENDING` … `CANCELLED`) |
| Time-range filter | Presets 24h / 7 days / 30 days, converted to `fromEpochMs` using `TimeProvider` |
| Incremental loading | 25-row pages using `offset`; `loadMore()` appends and de-duplicates by `commandId`; the full history is never held |
| Expired commands | `expired` flag or `EXPIRED` status renders an `EXPIRED` badge, warning tone, highlighted card |
| Loading / empty / error | Spinner card, `TARMSEmptyState`, `EmptyOrErrorStateCard` with retry |
| Completion time | `completedAtEpochMs` (mapped from backend `executedAtEpochMs`), else "Not completed" |
| Redaction | The API is called without `includeResult`; only `resultSummary`/`errorCode` are displayed |

## Sensitive-state handling

- `DisposableEffect` on the screen calls `clearSensitiveState()` when the screen leaves composition.
- `clearSensitiveState()` wipes commands, totals and pagination.
- Session-invalid failures (`SESSION_INVALID`, `UNAUTHORIZED`, `AUTH_REQUIRED`, `DEVICE_NOT_REGISTERED`, `BACKEND_NOT_CONFIGURED`) clear the list instead of leaving stale rows visible.

**Gap:** there is no application-wide auth/logout event bus, so revocation detected while the screen is closed is cleared on the next load rather than pushed instantly. Documented, not silently ignored.

## Tests

`app/src/test/java/com/tarms/app/ui/CommandHistoryAndAlertPreferencesRobolectricTest.kt`

- loading state renders spinner + filter controls
- populated state renders redacted summary, `EXPIRED` badge and propagates type/status/range selections
- `load more` invokes the pagination callback
- error state renders retry; empty state renders guidance

`app/src/test/java/com/tarms/app/ui/AdvancedViewModelsTest.kt`

- first page = 25 rows, `hasMore` true, total 30
- `loadMore()` requests `offset = 25` and ends pagination
- status filter resets offset to 0 and is forwarded
- 24h range sends `fromEpochMs = clock − 86 400 000`
- `clearSensitiveState()` empties commands and totals

**These tests were written but not executed**: `./gradlew :app:testDebugUnitTest` requires an Android SDK, which is absent on this machine.
