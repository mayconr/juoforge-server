package com.github.mayconr.juoserver.game.ui.gump.layout;

public interface Sized {
    int getWidth();

    int getHeight();

    /** Natural dimensions, independent of space assigned during a previous layout. */
    default int getPreferredWidth() { return getWidth(); }

    default int getPreferredHeight() { return getHeight(); }
}
