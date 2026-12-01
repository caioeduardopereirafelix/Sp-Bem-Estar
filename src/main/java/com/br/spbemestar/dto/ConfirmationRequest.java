package com.br.spbemestar.dto;

import jakarta.validation.constraints.NotNull;

public record ConfirmationRequest(@NotNull Boolean stillThere) {
}
