package net.augustus.commands.impl;

import net.augustus.commands.Command;
import net.augustus.discord.Discord;
import net.minecraft.util.EnumChatFormatting;

import java.util.Arrays;

public class IRCChatCommand extends Command {


    public void sendUsageMessage() {
        this.sendChat("§7" + this.getCommand() + " [§cMessage§7]");
    }

    public IRCChatCommand() {
        super("irc");
    }

    public void helpMessage() {
        this.sendChat("§c" + this.getCommand() + "§7 (Sends a message to IRCChat.)");
    }

    public void commandAction(String[] strings, String str) {
        if (!Discord.getInstance().isConnectedIRCChat()) {
            this.sendChat("IRC chat is offline (enable IRC and IRC-Chat).");
            return;
        }

        if (strings.length >= 2) {
            String message = String.join(" ", Arrays.copyOfRange(strings, 1, strings.length));

            for (EnumChatFormatting f : EnumChatFormatting.values()) {
                message = message.replace("&" + f.getFormattingCode(), "§" + f.getFormattingCode());
            }

            Discord.getInstance().sendIrcMessage(message);
            return;
        }

        this.sendUsageMessage();
    }
}
