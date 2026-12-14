# Admin and Realtime Notes

## Realtime duel refresh

- GameRoom refreshes room detail every 3 seconds.
- Gomoku refreshes board state every 1.5 seconds.
- Chinese Chess, Doudizhu, Mahjong and Werewolf pull `/api/games/rooms/{id}/actions` every 2 seconds.
- Each operation writes an action log, so the other player can see the latest operation without manual refresh.

## Super admin cleanup

The backend endpoint `DELETE /api/admin/users/permanent-delete` requires SUPER_ADMIN.
The confirmation text must be `PERMANENT_DELETE`.
The operation deletes user profile, OAuth bindings, friend data, posts, comments, likes, groups, chat messages, uploaded file records, game players, rooms, action logs, replays, verification codes and appeal records before deleting the account.

Do not use this operation for normal temporary account suspension. Use ban/unban first.
