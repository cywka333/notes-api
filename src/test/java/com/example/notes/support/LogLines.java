package com.example.notes.support;

import org.springframework.boot.test.system.CapturedOutput;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public final class LogLines {

    private LogLines() {
    }

    public static String singleLineContaining(CapturedOutput output, String fragment) {
        List<String> matching = output.getAll().lines().filter(line -> line.contains(fragment)).toList();
        assertThat(matching).as("log lines containing '%s'", fragment).hasSize(1);
        return matching.getFirst();
    }
}
