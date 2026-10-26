package me.pafias.pessentials.objects;

import net.kyori.adventure.text.Component;

public interface Messageable {
    boolean isOnline();
    String getName();

    void message(Component message);

    boolean isBlockingPMs();
    boolean isBlockingPMsFrom(Messageable sender);
    boolean isIgnoringPMsFrom(Messageable sender);

    boolean canBypassBlock();
    boolean canBypassIgnore();
    boolean canBypassMsgtoggle();

    boolean canColorize();

    boolean isAfk();
}
