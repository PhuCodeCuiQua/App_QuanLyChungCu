package com.example.quanlychungcu.core.common;

public interface DataCallback<T> {
    void onSuccess(T data);

    void onError(String message);
}
