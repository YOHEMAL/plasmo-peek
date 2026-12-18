package dev.yohemal.plasmopeek.core.speaker.impl;

import dev.yohemal.plasmopeek.core.speaker.Speaker;
import dev.yohemal.plasmopeek.core.speaker.Speaker.State;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Client-thread state. Keep arrival order within each group even when a player starts or stops talking. */
public final class SpeakerTracker {
    private final Map<UUID, Speaker> roster = new LinkedHashMap<>();
    private final Map<UUID, State> observed = new HashMap<>();
    private final Map<UUID, Long> speakingSince = new HashMap<>();
    private final List<Speaker> ordered = new ArrayList<>();
    private final List<Speaker> visible = Collections.unmodifiableList(ordered);

    public void hear(UUID id, String name) {
        observe(id, name, State.SPEAKING);
    }

    public void nearby(UUID id, String name) {
        observe(id, name, State.IDLE);
    }

    public void mutedSelf(UUID id, String name) {
        observe(id, name, State.MUTED);
    }

    private void observe(UUID id, String name, State state) {
        if (id == null || name == null || name.isBlank()) {
            return;
        }
        observed.merge(id, state, (first, second) -> {
            // A late voice packet must not override the local mute switch.
            if (first == State.MUTED || second == State.MUTED) return State.MUTED;
            return first == State.SPEAKING ? first : second;
        });
        var previous = roster.get(id);
        if (previous == null || !previous.name().equals(name)) {
            roster.put(id, new Speaker(id, name, state));
        }
    }

    public void finishTick() {
        roster.keySet().retainAll(observed.keySet());
        speakingSince.keySet().removeIf(id -> observed.get(id) != State.SPEAKING);
        ordered.clear();
        for (var entry : roster.entrySet()) {
            var player = entry.getValue();
            var state = observed.get(entry.getKey());
            if (player.state() != state) {
                player = new Speaker(player.id(), player.name(), state);
                entry.setValue(player);
            }
            if (player.speaking()) {
                // Start once per player, after merging all voice channels for this tick.
                speakingSince.computeIfAbsent(player.id(), ignored -> System.nanoTime());
                ordered.add(player);
            }
        }
        for (var player : roster.values()) {
            if (!player.speaking()) {
                ordered.add(player);
            }
        }
        observed.clear();
    }

    public List<Speaker> visible() {
        return visible;
    }

    public long speakingNanos(UUID id, long nowNanos) {
        Long start = speakingSince.get(id);
        return start == null ? 0 : nowNanos - start;
    }

    public void clear() {
        roster.clear();
        observed.clear();
        speakingSince.clear();
        ordered.clear();
    }
}
