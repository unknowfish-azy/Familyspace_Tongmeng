# FamilySpace Admin Realtime Final Edition

This package uses English-only file and directory names. It includes:

- realtime refresh for room detail and Gomoku board;
- realtime last-action panel for Chinese Chess, Doudizhu, Mahjong and Werewolf;
- SUPER_ADMIN backend cleanup API;
- frontend admin panel with permanent user deletion;
- database migration for verification-code long fields;
- local H2 profile for step-by-step testing.

## Default local super admin

- Email: admin@familyspace.local
- Password: Admin123456
- Admin page: /admin

## Local test on Windows

1. Install JDK 17, Maven, Node.js.
2. Double-click `scripts/start-backend-windows.cmd`.
3. Double-click `scripts/start-frontend-windows.cmd`.
4. Open http://localhost:5173.

## Local test on Linux or macOS

```bash
bash scripts/start-backend-linux-mac.sh
bash scripts/start-frontend-linux-mac.sh
```

## MySQL deployment note

Run `database/20260621_admin_cleanup_and_realtime.sql` if your old MySQL schema has short `device_hint`, `email`, `request_ip` fields.


## Admin game room cleanup

This edition adds administrator game room governance. Admin users can open `/admin`, view recent game rooms, delete a single stale room, or batch cleanup old rooms.

Safety confirmation text:

- Delete one room: `DELETE_ROOM`
- Batch cleanup rooms: `CLEANUP_ROOMS`

The cleanup deletes related game data in this order: replay records, action logs, room players, and the game room row. It is intended for stale waiting rooms, finished rooms, and test rooms that make the lobby too crowded.
