package com.hostelmanagement.app.utils;

import androidx.annotation.Nullable;

/** One-shot LiveData payload so messages and navigation are not replayed after rotation. */
public final class Event<T> {

    private final T content;
    private boolean handled = false;

    public Event(T content) {
        this.content = content;
    }

    @Nullable
    public synchronized T getContentIfNotHandled() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }
}
