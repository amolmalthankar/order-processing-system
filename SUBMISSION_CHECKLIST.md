# Submission Checklist

- [x] Repository is accessible with clean commit history
- [x] `README.md` includes setup, run, API, lifecycle
- [x] `AI_USAGE.md` is included and accurate
- [x] `./mvnw test` passes
- [x] Required features verified:
  - [x] create order with multiple items
  - [x] get by id
  - [x] list all and filter by status
  - [x] manual status update with transition guards
  - [x] cancel only from pending
  - [x] scheduler pending to processing every 5 min
- [x] Error responses are consistent (`400/404/409`)
- [x] No secrets committed
