package me.pafias.pessentials.objects;

public interface Messageable {

    boolean isOnline();

    String getName();

    void message(boolean colorize, String content);

    boolean isBlockingPMs();
    boolean isBlockingPMsFrom(Messageable sender);
    boolean isIgnoringPMsFrom(Messageable sender);

    boolean canBypassBlock();
    boolean canBypassIgnore();
    boolean canBypassMsgtoggle();

    boolean canColorize();

    boolean isAfk();

}
