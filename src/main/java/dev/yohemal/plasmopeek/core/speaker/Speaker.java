package dev.yohemal.plasmopeek.core.speaker;

import java.util.UUID;

public record Speaker(UUID id, String name, State state) {
    public enum State { IDLE, SPEAKING, MUTED }

    public Speaker(UUID id, String name, boolean speaking) {
        this(id, name, speaking ? State.SPEAKING : State.IDLE);
    }

    public boolean speaking() {
        return state == State.SPEAKING;
    }
}
