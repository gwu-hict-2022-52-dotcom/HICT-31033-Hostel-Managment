package com.hostelmanagement.app.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

/** Result wrapper passed from repositories to ViewModels to Views. */
public final class Resource<T> {

    public enum Status { SUCCESS, ERROR }

    @NonNull public final Status status;
    @Nullable public final T data;
    @StringRes public final int messageRes;

    private Resource(@NonNull Status status, @Nullable T data, @StringRes int messageRes) {
        this.status = status;
        this.data = data;
        this.messageRes = messageRes;
    }

    public static <T> Resource<T> success(@Nullable T data) {
        return new Resource<>(Status.SUCCESS, data, 0);
    }

    public static <T> Resource<T> success(@Nullable T data, @StringRes int messageRes) {
        return new Resource<>(Status.SUCCESS, data, messageRes);
    }

    public static <T> Resource<T> error(@StringRes int messageRes) {
        return new Resource<>(Status.ERROR, null, messageRes);
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }
}
