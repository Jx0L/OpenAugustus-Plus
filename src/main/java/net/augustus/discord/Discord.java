package net.augustus.discord;

import lombok.Getter;
import lombok.Setter;
import net.augustus.Augustus;
import net.augustus.discord.profile.Profile;
import net.augustus.discord.profile.Role;
import net.augustus.modules.misc.IRC;
import net.augustus.utils.ChatUtil;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.hooks.EventListener;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.ErrorResponse;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.jspecify.annotations.NonNull;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class Discord extends ListenerAdapter implements EventListener {

    @Getter
    private final static Discord instance = new Discord();

    private JDA jda;

    private MessageChannel IRC_CHAT_CHANNEL, IRC_SERVER_CHANNEL, OWNER_LIST_CHANNEL, MEDIA_LIST_CHANNEL;

    private long serverMessageID = -1;

    public static boolean connected = false;

    private long lastSend = 0;

    public static volatile List<String> ownerList = new CopyOnWriteArrayList<>();
    public static volatile List<String> mediaList = new CopyOnWriteArrayList<>();

    private static final long LIST_UPDATE_PERIOD_SECONDS = 30;
    private static final long CONNECT_TIMEOUT_SECONDS = 15;
    private static final int HISTORY_LIMIT = 100;

    private ScheduledExecutorService listScheduler;

    @Setter private volatile Consumer<String> chatListener;

    public void init() {
        connected = false;

        try {
            String token = new DiscordConnector("wh1te::L0uF::n3ur0n_n0_sl33p")
                .unmix("OFsmcU4iM1gfWHFQREA9GwFLQyEyLnJfJhh6Ji1fHE8MBUFXKnQUUxdaDxs3HUQhQjxKIyYvdD1FcgR0CwsxfX1vUCtHZDw6");

            jda = JDABuilder.createDefault(token)
                .enableIntents(GatewayIntent.MESSAGE_CONTENT)
                .setEnableShutdownHook(false)
                .addEventListeners(this)
                .build();

            awaitReady(jda);

            for (MessageChannel channel : jda.getGuilds().get(0).getTextChannels()) {
                String name = channel.getName();

                if (name.equals("irc-server")) {
                    IRC_SERVER_CHANNEL = channel;
                }

                if (name.equals("irc-chat")) {
                    IRC_CHAT_CHANNEL = channel;
                }

                if (name.equals("owner-list")) {
                    OWNER_LIST_CHANNEL = channel;
                }

                if (name.equals("media-list")) {
                    MEDIA_LIST_CHANNEL = channel;
                }
            }

            connected = true;
            ownerList = checkOwners();
            startListUpdater();
        } catch (Throwable e) {
            connected = false;
            stopListUpdater();

            if (jda != null) {
                jda.shutdownNow();
                jda = null;
            }
        }
    }

    private void awaitReady(JDA jda) throws Exception {
        CompletableFuture<Void> ready = CompletableFuture.runAsync(() -> {
            try {
                jda.awaitReady();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new CompletionException(e);
            }
        });

        ready.get(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private void startListUpdater() {
        stopListUpdater();

        listScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Discord-List");
            t.setDaemon(true);
            return t;
        });

        listScheduler.scheduleWithFixedDelay(() -> {
            try {
                if (connected) {
                    ownerList = checkOwners();
                    mediaList = checkMedia();
                }
            } catch (Throwable ignored) {
            }
        }, LIST_UPDATE_PERIOD_SECONDS, LIST_UPDATE_PERIOD_SECONDS, TimeUnit.SECONDS);
    }

    private void stopListUpdater() {
        if (listScheduler != null) {
            listScheduler.shutdownNow();
            listScheduler = null;
        }
    }

    public void stop() {
        stopListUpdater();
        if (!connected) return;
        deleteServerMessage();

        if (jda != null) {
            jda.shutdownNow();
            jda = null;
        }

        connected = false;
    }

    private void errorProcess(Throwable throwable) {
        if (throwable instanceof ErrorResponseException) {
            ErrorResponseException response = (ErrorResponseException) throwable;
            if (response.getErrorResponse() == ErrorResponse.UNKNOWN_MESSAGE) {
                serverMessageID = -1;
            }
        }
    }

    private void messageProcess(Message message) {
        serverMessageID = message.getIdLong();
    }

    public void sendServerMessage(String inGameName, String address) {
        if (!connected) return;
        String message = getDiscordName()
            + "~" + getWindowsName()
            + "~" + getName()
            + "~" + inGameName
            + "~" + address;

        if (serverMessageID != -1) {
            IRC_SERVER_CHANNEL.editMessageById(serverMessageID, message).queue(msg -> {}, err -> {
                this.errorProcess(err);
                IRC_SERVER_CHANNEL.sendMessage(message).queue(this::messageProcess);
            });
            return;
        }

        IRC_SERVER_CHANNEL.sendMessage(message).queue(this::messageProcess);
    }

    private void deleteServerMessage() {
        if (serverMessageID == -1 || !connected)
            return;

        IRC_SERVER_CHANNEL.deleteMessageById(serverMessageID).complete();
    }

    public void sendIrcMessage(String message) {
        String error = trySendIrcMessage(message);

        if (error != null) {
            ChatUtil.sendChat(error);
        }
    }

    public String trySendIrcMessage(String message) {
        if (!isConnectedIRCChat() || IRC_CHAT_CHANNEL == null)
            return "IRC chat is offline (enable IRC and IRC-Chat).";

        if (message == null || message.trim().isEmpty())
            return "Message is empty.";

        if (System.currentTimeMillis() - lastSend < 3000)
            return "Wait 3 seconds before resending the message.";

        if (isInvalidStr(message) || message.contains("~"))
            return "Message contains invalid characters (§ or ~).";

        lastSend = System.currentTimeMillis();

        IRC_CHAT_CHANNEL.sendMessage(getName() + "~" + " " + message).queue();
        return null;
    }

    private String formatChatMessage(String content) {
        if (isInvalidStr(content)) {
            return null;
        }

        String[] args = content.split("~");
        if (args.length != 2) {
            return null;
        }

        String name = args[0];
        String message = args[1];

        Profile profile = new Profile(name, getRoleFromName(name.toLowerCase()));

        return profile.getFormatedUserName() + message;
    }

    public String getName() {
        return Augustus.getInstance().getUsername();
    }

    public String getDiscordName() {
        String discordName = DiscordRpcManager.discordUsername;
        return discordName.isEmpty() ? "null" : discordName;
    }

    public String getWindowsName() {
        return System.getProperty("user.name");
    }

    public List<Profile> checkUsers() {
        List<Profile> profiles = new CopyOnWriteArrayList<>();

        if (connected) {
            for (Message message : fetchRecentMessages(IRC_SERVER_CHANNEL)) {
                String msg = message.getContentRaw();

                String[] args = msg.split("~", -1);

                if (args.length >= 5) {
                    String name = args[2];
                    String inGameName = args[3];
                    String address = args[4];

                    if (isInvalidStr(name)) {
                        continue;
                    }

                    profiles.add(new Profile(name, inGameName, address, getRoleFromName(name.toLowerCase())));
                }
            }
        }

        return profiles;
    }

    public List<String> checkOwners() {
        List<String> owners = new CopyOnWriteArrayList<>();

        if (connected) {
            for (Message message : fetchRecentMessages(OWNER_LIST_CHANNEL)) {
                owners.add(message.getContentRaw());
            }
        }

        return owners;
    }

    public List<String> checkMedia() {
        List<String> owners = new CopyOnWriteArrayList<>();

        if (connected) {
            for (Message message : fetchRecentMessages(MEDIA_LIST_CHANNEL)) {
                owners.add(message.getContentRaw());
            }
        }

        return owners;
    }

    private List<Message> fetchRecentMessages(MessageChannel channel) {
        if (channel == null) return Collections.emptyList();

        return channel.getHistory().retrievePast(HISTORY_LIMIT).complete();
    }

    @Override
    public void onMessageReceived(@NonNull MessageReceivedEvent event) {
        if (Augustus.getInstance().starting || !connected)
            return;

        MessageChannel channel = event.getChannel();

        if (channel != IRC_CHAT_CHANNEL)
            return;

        if (!isConnectedIRCChat())
            return;

        String line = formatChatMessage(event.getMessage().getContentRaw());

        if (line == null)
            return;

        Consumer<String> listener = chatListener;
        if (listener != null) {
            listener.accept(line);
        }

        ChatUtil.sendFormattedChat("IRC-Chat", line);
    }

    private Role getRoleFromName(String name) {
        Role role = Role.USER;

        if (ownerList.contains(name)) {
            role = Role.OWNER;
        }

        if (mediaList.contains(name)) {
            role = Role.MEDIA;
        }

        return role;
    }

    public boolean isConnectedIRCChat() {
        IRC irc = Augustus.getInstance().getModuleManager().irc;
        return connected && irc.isToggled() && irc.ircChat.getValue();
    }

    private boolean isInvalidStr(String str) {
        return str.contains("§");
    }
}