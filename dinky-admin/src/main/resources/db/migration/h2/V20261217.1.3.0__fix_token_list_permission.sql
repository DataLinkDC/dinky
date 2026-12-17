-- Align Token menu permission with three-segment Sa-Token checks so admin (*:*:*) can list tokens.
UPDATE dinky_sys_menu
SET perms = 'auth:token:list'
WHERE perms = 'auth:token';
