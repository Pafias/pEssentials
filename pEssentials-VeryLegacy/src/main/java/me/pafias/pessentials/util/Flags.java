package me.pafias.pessentials.util;

import java.util.ArrayList;
import java.util.List;

/**
 * A small version of pUtils' option parser for this Java 7 build: -s / --silent style flags and
 * -w world / --world=world style values, anywhere in the arguments. Everything after "--" is positional.
 * Unlike the pUtils one there are no combined short flags (-sd) and unknown options are left as positionals.
 */
public final class Flags {

    private final List<String> positionals = new ArrayList<>();
    private final List<String> options = new ArrayList<>();

    private Flags() {
    }

    /**
     * @param valueOptions short and long names of the options that take a value, e.g. "w", "world"
     */
    public static Flags parse(String[] args, String... valueOptions) {
        final Flags flags = new Flags();
        boolean optionsDone = false;
        for (int i = 0; i < args.length; i++) {
            final String arg = args[i];
            if (optionsDone || !isOption(arg)) {
                flags.positionals.add(arg);
                continue;
            }
            if (arg.equals("--")) {
                optionsDone = true;
                continue;
            }
            final String name = arg.startsWith("--") ? arg.substring(2) : arg.substring(1);
            if (name.contains("=")) {
                flags.options.add(name);
            } else if (contains(valueOptions, name) && i + 1 < args.length) {
                flags.options.add(name + "=" + args[++i]);
            } else {
                flags.options.add(name);
            }
        }
        return flags;
    }

    // Negative numbers are values, not options
    private static boolean isOption(String arg) {
        if (arg.length() < 2 || arg.charAt(0) != '-') return false;
        final char c = arg.charAt(1);
        return !(Character.isDigit(c) || c == '.');
    }

    private static boolean contains(String[] names, String name) {
        for (String n : names)
            if (n.equals(name)) return true;
        return false;
    }

    public boolean has(String shortName, String longName) {
        for (String option : options) {
            final String name = option.contains("=") ? option.substring(0, option.indexOf('=')) : option;
            if (name.equals(longName) || name.equalsIgnoreCase(shortName)) return true;
        }
        return false;
    }

    public String value(String shortName, String longName, String fallback) {
        for (String option : options) {
            final int eq = option.indexOf('=');
            if (eq < 0) continue;
            final String name = option.substring(0, eq);
            if (name.equals(longName) || name.equalsIgnoreCase(shortName)) return option.substring(eq + 1);
        }
        return fallback;
    }

    public String[] args() {
        return positionals.toArray(new String[0]);
    }

    /**
     * The new state for a toggle: forced by --on or --off, otherwise the opposite of the current state.
     */
    public boolean toggle(boolean current) {
        if (has("on", "on")) return true;
        if (has("off", "off")) return false;
        return !current;
    }

}
