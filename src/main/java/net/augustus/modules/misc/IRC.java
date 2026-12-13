package net.augustus.modules.misc;

import net.augustus.discord.Discord;
import net.augustus.discord.profile.Profile;
import net.augustus.modules.Categorys;
import net.augustus.modules.Module;
import net.augustus.settings.BooleanValue;
import net.augustus.utils.ChatUtil;

import java.awt.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class IRC extends Module {

    private ScheduledExecutorService scheduler;

    public static List<Profile> profiles = new CopyOnWriteArrayList<>();

    public BooleanValue ircChat = new BooleanValue(this, "IRC-Chat", true);

    public IRC() {
        super("IRC", "IRC", new Color(50, 168, 149), Categorys.MISC);
    }

    @Override
    public void onEnable() {
        if (!Discord.connected) {
            ChatUtil.sendChat("You are not connected to the server.");
            return;
        }

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "IRC-Task");
            t.setDaemon(true);
            return t;
        });

        scheduler.scheduleWithFixedDelay(() -> {
            try {
                profiles = Discord.getInstance().checkUsers();
            } catch (Throwable ignored) {
            }
        }, 0, 10, TimeUnit.SECONDS);
    }

    @Override
    public void onDisable() {
        if (!Discord.connected) return;
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
        if (profiles != null) profiles.clear();
    }

    @Override
    public void updateEventSubscriptions() {

    }
}