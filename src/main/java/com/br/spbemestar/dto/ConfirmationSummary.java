package com.br.spbemestar.dto;

import java.time.Instant;

public record ConfirmationSummary(long stillThere, long fixed, int fixedNeeded, Instant lastStillThereAt,
                                  boolean resolved) {
}
