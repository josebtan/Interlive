package me.gosdev.chatpointsttv.Actions;

import org.bukkit.entity.Player;

import me.gosdev.chatpointsttv.ChatPointsTTV;
import me.gosdev.chatpointsttv.Modes.Mode;
import me.gosdev.chatpointsttv.Modes.ModeManager;

/** MODE {MODE NAME} {ACTION} [ARGUMENTS]: an interaction with the mode the streamer is doing. Ignored if the mode isn't active for them. */
public class ModeAction extends BaseAction {
    private final Player player;
    private final String modeId;
    private final String action;
    private final String[] args;

    public ModeAction(Player player, String modeId, String action, String[] args) {
        this.player = player;
        this.modeId = modeId;
        this.action = action;
        this.args = args;
    }

    @Override
    public void run() {
        Mode mode = ModeManager.get(modeId);
        if (mode == null || !mode.isActive(player)) return;

        String error = mode.onAction(player, action, args);
        if (error != null) ChatPointsTTV.log.warning("Interlive: MODE " + modeId + " " + action + ": " + error);
    }
}
