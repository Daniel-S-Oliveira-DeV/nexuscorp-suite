package br.com.nexuscorp.desktop.service;

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class FxAsync {

    private static final ExecutorService EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private FxAsync() {
    }

    public static <T> Task<T> run(
            Callable<T> backgroundWork,
            Consumer<T> onSuccess,
            Consumer<Throwable> onError
    ) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return backgroundWork.call();
            }
        };

        task.setOnSucceeded(evt -> {
            if (onSuccess != null) {
                onSuccess.accept(task.getValue());
            }
        });

        task.setOnFailed(evt -> {
            if (onError != null) {
                onError.accept(task.getException());
            }
        });

        EXECUTOR.submit(task);
        return task;
    }

    public static void runVoid(
            RunnableWithException backgroundWork,
            Runnable onSuccess,
            Consumer<Throwable> onError
    ) {
        run(() -> {
            backgroundWork.run();
            return null;
        }, ignored -> {
            if (onSuccess != null) {
                onSuccess.run();
            }
        }, onError);
    }

    public static void shutdown() {
        EXECUTOR.shutdownNow();
    }

    @FunctionalInterface
    public interface RunnableWithException {
        void run() throws Exception;
    }
}