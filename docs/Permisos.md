# Permisos

| Permiso | Por defecto | Uso |
| --- | --- | --- |
| `interlive.manage` | operadores | Administrador: todos los comandos y el menú de admin |
| `interlive.streamer` | nadie | `/il menu` con el panel de su propia cuenta |
| `interlive.target` | nadie | Ya no se usa |
| `interlive.broadcast` | todos | Ya no se usa |

Los permisos de ChatPointsTTV (`chatpointsttv.manage` y `chatpointsttv.streamer`) siguen funcionando: conceden los nuevos.

## Dar permiso de streamer
```
/il set <jugador> streamer true
```
Con un plugin de permisos (LuckPerms, etc.) también puedes asignar `interlive.streamer` directamente.

Un streamer **solo** puede usar `/il menu` y `/il test`; el resto de comandos requieren `interlive.manage`.
