# Admin room cleanup

This module adds admin room management to reduce stale game rooms.

Backend endpoints:

- `GET /api/admin/game-rooms` list latest 200 game rooms.
- `DELETE /api/admin/game-rooms/{roomId}` delete one room. Body: `{ "confirmText": "DELETE_ROOM" }`.
- `POST /api/admin/game-rooms/cleanup` batch cleanup. Body: `{ "status": "FINISHED", "olderThanHours": 24, "confirmText": "CLEANUP_ROOMS" }`.

Frontend page:

- `/admin` adds a room governance panel.
- Supports single-room delete and batch cleanup.

Deleted tables:

- `game_replay`
- `game_action_log`
- `game_player`
- `game_room`
