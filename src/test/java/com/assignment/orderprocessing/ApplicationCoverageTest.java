package com.assignment.orderprocessing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class ApplicationCoverageTest {

    @Test
    void main_runs() {
        // We call main with --server.port=0 to prevent it from actually binding to a port 
        // if another instance is running, though in most CI/UT environments this is just to cover the line.
        assertDoesNotThrow(() -> OrderProcessingSystemApplication.main(new String[]{"--server.port=0"}));
    }
}
