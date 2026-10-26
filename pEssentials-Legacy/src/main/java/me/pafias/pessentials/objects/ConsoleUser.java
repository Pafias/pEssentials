package me.pafias.pessentials.objects;

import me.pafias.putils.LCC;
import org.bukkit.Bukkit;

public class ConsoleUser implements Messageable {

    @Override
    public boolean isOnline() {
        return true;
    }

    @Override
    public String getName() {
        return "@Console";
    }

    @Override
    public void message(boolean colorize, String content) {
        Bukkit.getConsoleSender().sendMessage(colorize ? LCC.t(content) : content);
    }

    @Override
    public boolean isBlockingPMs() {
        return false;
    }

    @Override
    public boolean isBlockingPMsFrom(Messageable sender) {
        return false;
    }

    @Override
    public boolean isIgnoringPMsFrom(Messageable sender) {
        return false;
    }

    @Override
    public boolean canBypassBlock() {
        return true;
    }

    @Override
    public boolean canBypassIgnore() {
        return true;
    }

    @Override
    public boolean canBypassMsgtoggle() {
        return true;
    }

    @Override
    public boolean isAfk() {
        return false;
    }

    @Override
    public boolean canColorize() {
        return true;
    }

}
