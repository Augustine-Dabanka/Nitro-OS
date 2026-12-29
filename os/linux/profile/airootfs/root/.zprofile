# NITRO Linux live session autostart (zsh, tty1).
if [ -z "${DISPLAY}" ] && [ "${XDG_VTNR:-0}" -eq 1 ]; then
  exec startx /usr/local/bin/nitro-session -- :0 vt1 -keeptty
fi
