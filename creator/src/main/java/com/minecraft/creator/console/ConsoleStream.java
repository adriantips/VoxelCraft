package com.minecraft.creator.console;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * A {@link PrintStream} that routes output by thread: lines written from the
 * embedded game thread (or any thread in its {@link ThreadGroup}) go to the
 * console sink; everything else passes through to the real stream. Lines are
 * buffered per thread and emitted on newline.
 */
public final class ConsoleStream extends PrintStream {

    public ConsoleStream(PrintStream real, ThreadGroup gameGroup, Consumer<String> consoleSink) {
        super(new Router(real, gameGroup, consoleSink), true, StandardCharsets.UTF_8);
    }

    private static final class Router extends OutputStream {
        private final PrintStream real;
        private final ThreadGroup gameGroup;
        private final Consumer<String> sink;
        private final ThreadLocal<ByteArrayOutputStream> buffers =
                ThreadLocal.withInitial(ByteArrayOutputStream::new);

        Router(PrintStream real, ThreadGroup gameGroup, Consumer<String> sink) {
            this.real = real;
            this.gameGroup = gameGroup;
            this.sink = sink;
        }

        private boolean isGameThread() {
            ThreadGroup g = Thread.currentThread().getThreadGroup();
            while (g != null) {
                if (g == gameGroup) {
                    return true;
                }
                g = g.getParent();
            }
            return false;
        }

        @Override
        public void write(int b) {
            ByteArrayOutputStream buf = buffers.get();
            if (b == '\n') {
                flushLine(buf);
            } else if (b != '\r') {
                buf.write(b);
            }
        }

        @Override
        public void write(byte[] b, int off, int len) {
            for (int i = 0; i < len; i++) {
                write(b[off + i]);
            }
        }

        private void flushLine(ByteArrayOutputStream buf) {
            String line = buf.toString(StandardCharsets.UTF_8);
            buf.reset();
            if (isGameThread()) {
                sink.accept(line);
            } else {
                real.println(line);
            }
        }

        @Override
        public void flush() {
            real.flush();
        }
    }
}
