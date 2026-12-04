package com.ssthub.application.outbox;

/** Control port of the simulated integration target. A real target (e.g. SQS) would not offer it. */
public interface TargetSimulation {

    TargetStatus status();

    void changeMode(TargetMode mode);
}
