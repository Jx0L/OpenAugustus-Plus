package smtc;

import lombok.Getter;

import java.util.Objects;

@Getter
public class TrackInfo {

    long version;

    String title;
    String artist;

    int playbackStatus;
    boolean available;
    byte[] artworkBytes;

    public TrackInfo(long version, String title, String artist, int playbackStatus, boolean available, byte[] artworkBytes) {
        this.version = version;
        this.title = title;
        this.artist = artist;
        this.playbackStatus = playbackStatus;
        this.available = available;
        this.artworkBytes = artworkBytes;
    }

    enum Status {
        CLOSED, OPENED, CHANGING, STOPPED, PLAYING, PAUSED
    }

    public static final TrackInfo EMPTY =
            new TrackInfo(0L, "", "", Status.CLOSED.ordinal(), false, null);

    public boolean isPlaying() {
        return playbackStatus == Status.PLAYING.ordinal();
    }

    public boolean isPaused() {
        return playbackStatus == Status.PAUSED.ordinal();
    }

    public boolean isSame(TrackInfo info) {
        if (info == null) {
            return false;
        }

        String title = info.getTitle();
        String artist = info.getArtist();
        int playbackStatus = info.getPlaybackStatus();

        return Objects.equals(title, getTitle()) &&
            Objects.equals(artist, getArtist()) &&
            playbackStatus == getPlaybackStatus();
    }
}