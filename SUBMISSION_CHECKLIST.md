# Submission Checklist

- [ ] Repository is accessible with clean commit history
- [ ] `README.md` includes setup, run, API, lifecycle
- [ ] `AI_USAGE.md` is included and accurate
- [ ] `./mvnw test` passes
- [ ] Required features verified:
  - [ ] create order with multiple items
  - [ ] get by id
  - [ ] list all and filter by status
  - [ ] manual status update with transition guards
  - [ ] cancel only from pending
  - [ ] scheduler pending to processing every 5 min
- [ ] Error responses are consistent (`400/404/409`)
- [ ] No secrets committed
